package com.hamrosociety.mapper;

import com.hamrosociety.dto.response.UserResponse;
import com.hamrosociety.model.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    /** passwordHash is never copied. */
    public UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getPhone(),
                user.getEmail(),
                user.getPlatformRole()
        );
    }
}
