package com.hamrosociety.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.hamrosociety.ApiTestBase;
import com.hamrosociety.enums.HouseholdStatus;
import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.model.Household;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.repository.FundRepository;
import com.hamrosociety.service.Interface.FeeInvoiceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyTest extends ApiTestBase {

    @Autowired private FundRepository funds;
    @Autowired private FeeInvoiceService feeInvoiceService;

    private TestSociety a;
    private TestSociety b;
    private Household home;
    private String fundId;

    @BeforeEach
    void setUp() throws Exception {
        a = newSociety("A");
        b = newSociety("B");
        home = newHousehold(a.society(), "H-1", a.resident());
        fundId = post(a.committeeToken(), "/api/funds", Map.of("name", "Main")).id();
    }

    // ---------- fees ----------

    @Test
    void invoicesAreCreatedOnceForActiveHouseholds() throws Exception {
        newHousehold(a.society(), "H-2");
        Household inactive = newHousehold(a.society(), "H-3");
        inactive.setStatus(HouseholdStatus.INACTIVE);
        households.save(inactive);
        String fee = feeType("MONTHLY", "500.00");

        Result first = createInvoices(fee, "2026-01-01");
        assertThat(first.data().get("created").asInt()).isEqualTo(2);
        assertThat(notificationCount(a.resident())).isEqualTo(1);

        // Same month with another start day is still the same period
        Result again = createInvoices(fee, "2026-01-15");
        assertThat(again.data().get("created").asInt()).isZero();
        assertThat(again.data().get("skipped").asInt()).isEqualTo(2);
        assertThat(createInvoices(fee, "2026-02-01").data().get("created").asInt()).isEqualTo(2);
        assertThat(get(a.adminToken(), "/api/invoices").data().get("totalItems").asInt()).isEqualTo(4);
        assertThat(get(a.adminToken(), "/api/invoices?status=UNPAID&feeTypeId=" + fee + "&householdId=" + home.getId())
                .items()).hasSize(2);
    }

    @Test
    void twoClicksDoNotCreateInvoicesTwice() throws Exception {
        String fee = feeType("YEARLY", "500.00");
        assertThat(together(() -> createInvoices(fee, "2026-01-01"), () -> createInvoices(fee, "2026-01-01")))
                .containsOnly(201);
        assertThat(get(a.adminToken(), "/api/invoices").items()).hasSize(1);
    }

    @Test
    void paymentUpdatesInvoiceFundAndTransactionTogether() throws Exception {
        String invoice = invoice("500.00");
        Result partial = pay(invoice, "200.00");
        assertThat(partial.status()).isEqualTo(201);
        assertThat(invoiceStatus(invoice)).isEqualTo("PARTIAL");
        assertThat(balance()).isEqualByComparingTo("200");

        assertThat(pay(invoice, "300.01").status()).isEqualTo(409);
        assertThat(pay(invoice, "0").status()).isEqualTo(400);
        assertThat(pay(invoice, "1.001").status()).isEqualTo(400);
        assertThat(balance()).isEqualByComparingTo("200");

        Result full = pay(invoice, "300.00");
        assertThat(invoiceStatus(invoice)).isEqualTo("PAID");
        assertThat(balance()).isEqualByComparingTo("500");
        assertThat(full.data().get("receiptNo").asText()).isNotEqualTo(partial.data().get("receiptNo").asText());
        assertThat(pay(invoice, "1").status()).isEqualTo(409);
        assertThat(get(a.adminToken(), "/api/transactions?type=INCOME").items()).hasSize(2);
        assertThat(notificationCount(a.resident())).isEqualTo(3);
    }

    @Test
    void oneMemberCanPayWithoutAnInvoice() throws Exception {
        String member = a.resident().getId().toString();
        Result paid = post(a.committeeToken(), "/api/payments", direct(Map.of("memberId", member, "note", "Hall booking")));
        assertThat(paid.status()).isEqualTo(201);
        assertThat(paid.data().get("paidBy").asText()).isEqualTo(a.resident().getFullName());
        assertThat(paid.data().get("paidById").asText()).isEqualTo(member);
        assertThat(paid.data().get("invoiceId").isNull()).isTrue();
        assertThat(balance()).isEqualByComparingTo("250");
        assertThat(get(a.residentToken(), "/api/payments/mine").items().get(0).get("note").asText()).isEqualTo("Hall booking");
        assertThat(get(a.adminToken(), "/api/transactions?type=INCOME").items().get(0).get("category").asText()).isEqualTo("OTHER");
        assertThat(post(a.adminToken(), "/api/payments",
                direct(Map.of("householdId", home.getId(), "note", "Donation"))).status()).isEqualTo(201);
        assertThat(balance()).isEqualByComparingTo("500");

        // Who and what for are needed, and only people of this society can pay
        assertThat(post(a.adminToken(), "/api/payments", direct(Map.of("memberId", member))).status()).isEqualTo(400);
        assertThat(post(a.adminToken(), "/api/payments", direct(Map.of("note", "x"))).status()).isEqualTo(400);
        assertThat(post(a.adminToken(), "/api/payments",
                direct(Map.of("memberId", a.committee().getId(), "note", "x"))).status()).isEqualTo(400); // no household
        assertThat(post(a.adminToken(), "/api/payments",
                direct(Map.of("memberId", b.resident().getId(), "note", "x"))).status()).isEqualTo(404);
        assertThat(balance()).isEqualByComparingTo("500");
    }

    @Test
    void aMemberCanPayOnlyTheirOwnHouseholdsInvoice() throws Exception {
        String invoice = invoice("500.00");
        Map<String, Object> body = new HashMap<>(payment(invoice, fundId, "100"));
        body.put("memberId", a.admin().getId());
        assertThat(post(a.adminToken(), "/api/payments", body).status()).isEqualTo(400);
        assertThat(invoiceStatus(invoice)).isEqualTo("UNPAID");
        body.put("memberId", a.resident().getId());
        assertThat(post(a.adminToken(), "/api/payments", body).data().get("paidBy").asText())
                .isEqualTo(a.resident().getFullName());
        assertThat(invoiceStatus(invoice)).isEqualTo("PARTIAL");
    }

    @Test
    void failedFundSavesNothing() throws Exception {
        String invoice = invoice("500.00");
        String otherFund = post(b.adminToken(), "/api/funds", Map.of("name", "B fund")).id();
        assertThat(post(a.adminToken(), "/api/payments", payment(invoice, otherFund, "100")).status()).isEqualTo(404);
        put(a.adminToken(), "/api/funds/" + fundId, Map.of("name", "Main", "active", false));
        assertThat(pay(invoice, "100").status()).isEqualTo(409);
        assertThat(invoiceStatus(invoice)).isEqualTo("UNPAID");
        assertThat(get(a.adminToken(), "/api/payments").items()).isEmpty();
    }

    @Test
    void twoPaymentsAtTheSameTimeCannotOverpay() throws Exception {
        String invoice = invoice("500.00");
        assertThat(together(() -> pay(invoice, "300"), () -> pay(invoice, "300"))).containsExactlyInAnyOrder(201, 409);
        assertThat(balance()).isEqualByComparingTo("300");
    }

    @Test
    void lateInvoiceIsOverdueUntilFullyPaid() throws Exception {
        String invoice = invoice("500.00");
        jdbc.update("UPDATE fee_invoices SET due_date = ?", LocalDate.now());
        assertThat(feeInvoiceService.markOverdue()).isZero();
        jdbc.update("UPDATE fee_invoices SET due_date = ?", LocalDate.now().minusDays(1));
        assertThat(feeInvoiceService.markOverdue()).isEqualTo(1);
        pay(invoice, "100");
        assertThat(invoiceStatus(invoice)).isEqualTo("OVERDUE");
        pay(invoice, "400");
        assertThat(invoiceStatus(invoice)).isEqualTo("PAID");
        assertThat(feeInvoiceService.markOverdue()).isZero();
    }

    @Test
    void residentSeesOnlyTheirOwnHousehold() throws Exception {
        SocietyMember neighbour = newMember(a.society(), MemberRole.RESIDENT);
        newHousehold(a.society(), "H-2", neighbour);
        invoice("500.00");
        String neighbourInvoice = get(token(neighbour), "/api/invoices/mine").items().get(0).get("id").asText();
        pay(neighbourInvoice, "100");

        assertThat(get(a.residentToken(), "/api/invoices/mine").items()).hasSize(1);
        assertThat(get(a.residentToken(), "/api/payments/mine").items()).isEmpty();
        assertThat(get(token(neighbour), "/api/payments/mine").items()).hasSize(1);
        assertThat(get(a.residentToken(), "/api/invoices/" + neighbourInvoice).status()).isEqualTo(404);
        assertThat(get(token(newMember(a.society(), MemberRole.RESIDENT)), "/api/invoices/mine").items()).isEmpty();
        for (String path : List.of("/api/invoices", "/api/payments", "/api/transactions", "/api/fee-types")) {
            assertThat(get(a.residentToken(), path).status()).isEqualTo(403);
        }
        assertThat(post(a.residentToken(), "/api/payments", payment(neighbourInvoice, fundId, "1")).status()).isEqualTo(403);
    }

    @Test
    void anotherSocietysMoneyIsNotFound() throws Exception {
        String invoice = invoice("500.00");
        assertThat(get(b.adminToken(), "/api/invoices/" + invoice).status()).isEqualTo(404);
        assertThat(post(b.adminToken(), "/api/payments", payment(invoice, fundId, "1")).status()).isEqualTo(404);
        assertThat(put(b.adminToken(), "/api/funds/" + fundId, Map.of("name", "X", "active", true)).status()).isEqualTo(404);
        assertThat(get(b.adminToken(), "/api/invoices").items()).isEmpty();
        assertThat(get(b.adminToken(), "/api/funds").data()).isEmpty();
        assertThat(post(b.adminToken(), "/api/transactions/expenses", expense("1")).status()).isEqualTo(404);
    }

    // ---------- funds ----------

    @Test
    void committeeExpenseNeedsAdminApproval() throws Exception {
        fillFund("1000");
        String id = recordExpense(a.committeeToken(), "400").id();
        assertThat(balance()).isEqualByComparingTo("1000");
        assertThat(post(a.committeeToken(), "/api/transactions/" + id + "/approve", null).status()).isEqualTo(403);

        assertThat(post(a.adminToken(), "/api/transactions/" + id + "/approve", null).status()).isEqualTo(200);
        assertThat(balance()).isEqualByComparingTo("600");
        assertThat(post(a.adminToken(), "/api/transactions/" + id + "/approve", null).status()).isEqualTo(409);
        assertThat(post(a.adminToken(), "/api/transactions/" + id + "/reject", null).status()).isEqualTo(409);

        String rejected = recordExpense(a.committeeToken(), "100").id();
        assertThat(post(a.adminToken(), "/api/transactions/" + rejected + "/reject", null).status()).isEqualTo(200);
        assertThat(balance()).isEqualByComparingTo("600");
    }

    @Test
    void balanceNeverGoesBelowZero() throws Exception {
        fillFund("100");
        assertThat(recordExpense(a.adminToken(), "100.01").status()).isEqualTo(409);
        String pending = recordExpense(a.committeeToken(), "500").id();
        assertThat(post(a.adminToken(), "/api/transactions/" + pending + "/approve", null).status()).isEqualTo(409);
        assertThat(get(a.adminToken(), "/api/transactions?status=PENDING").items()).hasSize(1);
        assertThat(recordExpense(a.adminToken(), "100").data().get("approvalStatus").asText()).isEqualTo("APPROVED");
        assertThat(balance()).isEqualByComparingTo("0");
    }

    @Test
    void twoExpensesAtTheSameTimeCannotSpendTheSameMoney() throws Exception {
        fillFund("1000");
        assertThat(together(() -> recordExpense(a.adminToken(), "700"), () -> recordExpense(a.adminToken(), "700")))
                .containsExactlyInAnyOrder(201, 409);
        assertThat(balance()).isEqualByComparingTo("300");
    }

    @Test
    void sameExpenseApprovedTwiceIsPaidOnce() throws Exception {
        fillFund("1000");
        String id = recordExpense(a.committeeToken(), "300").id();
        Callable<Result> approve = () -> post(a.adminToken(), "/api/transactions/" + id + "/approve", null);
        assertThat(together(approve, approve)).containsExactlyInAnyOrder(200, 409);
        assertThat(balance()).isEqualByComparingTo("700");
    }

    @Test
    void membersSeeBalancesAndSummaryOfApprovedMoney() throws Exception {
        pay(invoice("500.00"), "500");
        recordExpense(a.adminToken(), "120");
        recordExpense(a.committeeToken(), "50"); // still PENDING
        assertThat(get(a.residentToken(), "/api/funds").data().get(0).get("balance").decimalValue()).isEqualByComparingTo("380");
        JsonNode summary = get(a.residentToken(), "/api/funds/summary").data();
        assertThat(summary.get("totalIncome").decimalValue()).isEqualByComparingTo("500");
        assertThat(summary.get("totalExpense").decimalValue()).isEqualByComparingTo("120");
        assertThat(summary.get("totalBalance").decimalValue()).isEqualByComparingTo("380");
        assertThat(get(a.residentToken(), "/api/funds/summary?to=2000-01-01").data().get("categories")).isEmpty();
        assertThat(recordExpense(a.residentToken(), "1").status()).isEqualTo(403);
        assertThat(post(a.residentToken(), "/api/funds", Map.of("name", "Mine")).status()).isEqualTo(403);
    }

    // ---------- helpers ----------

    private String feeType(String frequency, String amount) throws Exception {
        Result result = post(a.committeeToken(), "/api/fee-types",
                Map.of("name", "Fee " + frequency, "amount", amount, "frequency", frequency));
        assertThat(result.status()).isEqualTo(201);
        return result.id();
    }

    private Result createInvoices(String feeTypeId, String start) throws Exception {
        return post(a.committeeToken(), "/api/invoices",
                Map.of("feeTypeId", feeTypeId, "periodStart", start, "dueDate", "2099-01-01"));
    }

    /** The invoice of the resident's household. */
    private String invoice(String amount) throws Exception {
        createInvoices(feeType("MONTHLY", amount), "2026-01-01");
        return get(a.residentToken(), "/api/invoices/mine").items().get(0).get("id").asText();
    }

    private String invoiceStatus(String id) throws Exception {
        return get(a.residentToken(), "/api/invoices/" + id).data().get("status").asText();
    }

    private Map<String, Object> payment(String invoiceId, String fund, String amount) {
        return Map.of("invoiceId", invoiceId, "fundId", fund, "amount", amount, "method", "ESEWA", "transactionRef", "E-1");
    }

    private Map<String, Object> direct(Map<String, Object> who) {
        Map<String, Object> body = new HashMap<>(who);
        body.putAll(Map.of("fundId", fundId, "amount", "250", "method", "CASH"));
        return body;
    }

    private Result pay(String invoiceId, String amount) throws Exception {
        return post(a.committeeToken(), "/api/payments", payment(invoiceId, fundId, amount));
    }

    private Map<String, Object> expense(String amount) {
        return Map.of("fundId", fundId, "category", "MAINTENANCE", "amount", amount,
                "date", LocalDate.now().toString(), "description", "Pipe repair");
    }

    private Result recordExpense(String token, String amount) throws Exception {
        return post(token, "/api/transactions/expenses", expense(amount));
    }

    private void fillFund(String amount) {
        jdbc.update("UPDATE funds SET balance = ? WHERE name = 'Main'", new BigDecimal(amount));
    }

    private BigDecimal balance() {
        return funds.findById(UUID.fromString(fundId)).orElseThrow().getBalance();
    }
}
