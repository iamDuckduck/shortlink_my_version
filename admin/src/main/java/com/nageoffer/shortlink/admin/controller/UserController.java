package com.nageoffer.shortlink.admin.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * admin control layer
 */
@RestController
public class UserController {

    /**
     * get user info by username
     */
    @GetMapping("/api/shortlink/v1/user/{username}")
    public String getUserByUsername(@PathVariable String username){
        return "Hello "+username;
    }
}
