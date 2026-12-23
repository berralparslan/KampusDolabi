package com.kampusdolabi.server.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.jdbc.core.JdbcTemplate;

@RestController
public class TestController {

    private final JdbcTemplate jdbcTemplate;

    public TestController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/api/test")
    public String test() {

        jdbcTemplate.queryForObject(
                "SELECT 1", Integer.class);

        return "Kampus Dolabi sunucusu ve MySQL baglantisi basarili!";
    }
}
