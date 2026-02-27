package com.faisal.bookStore.dto.request;

import lombok.Data;

@Data
public class UpdateUserRequest {
    private String name;
    private String password;
}
