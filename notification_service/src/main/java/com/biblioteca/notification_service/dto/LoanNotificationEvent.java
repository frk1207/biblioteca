package com.biblioteca.notification_service.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LoanNotificationEvent {
    private String username;
    private String isbn;
    private String email; 
    private String message;
}