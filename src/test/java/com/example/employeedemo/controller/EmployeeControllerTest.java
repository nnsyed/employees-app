package com.example.employeedemo.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.employees-file=target/test-employees.json")
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getAllReturnsSeededEmployees() throws Exception {
        mockMvc.perform(get("/api/employees"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    void getByIdReturnsEmployee() throws Exception {
        mockMvc.perform(get("/api/employees/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.name").value("Alice Johnson"));
    }

    @Test
    void getByIdReturns404ForUnknownId() throws Exception {
        mockMvc.perform(get("/api/employees/9999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void createAssignsIdAndReturns201() throws Exception {
        mockMvc.perform(post("/api/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Carol Doe","role":"QA Engineer","email":"carol@example.com"}"""))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.name").value("Carol Doe"));
    }

    @Test
    void createIgnoresClientSuppliedId() throws Exception {
        mockMvc.perform(post("/api/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"id":500,"name":"Dan Roe","role":"SRE","email":"dan@example.com"}"""))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(org.hamcrest.Matchers.not(500)));
    }

    @Test
    void createRejectsBlankNameAndBadEmail() throws Exception {
        mockMvc.perform(post("/api/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"  ","role":"Dev","email":"not-an-email"}"""))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.name").exists())
            .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void updateChangesExistingEmployee() throws Exception {
        mockMvc.perform(put("/api/employees/2")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Bob Smith","role":"Director of Product","email":"bob@example.com"}"""))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(2))
            .andExpect(jsonPath("$.role").value("Director of Product"));

        mockMvc.perform(get("/api/employees/2"))
            .andExpect(jsonPath("$.role").value("Director of Product"));
    }

    @Test
    void updateReturns404InsteadOfCreatingUnknownId() throws Exception {
        mockMvc.perform(put("/api/employees/4242")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Ghost","role":"Nobody","email":"ghost@example.com"}"""))
            .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/employees/4242"))
            .andExpect(status().isNotFound());
    }

    @Test
    void updatePreservesListOrder() throws Exception {
        mockMvc.perform(put("/api/employees/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Alice Johnson","role":"Staff Engineer","email":"alice@example.com"}"""))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/employees"))
            .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void deleteRemovesEmployeeAndThenReturns404() throws Exception {
        String body = """
            {"name":"Temp Person","role":"Intern","email":"temp@example.com"}""";

        String location = mockMvc.perform(post("/api/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getHeader("Location");

        String path = java.net.URI.create(location).getPath();

        mockMvc.perform(delete(path)).andExpect(status().isNoContent());
        mockMvc.perform(get(path)).andExpect(status().isNotFound());
        mockMvc.perform(delete(path)).andExpect(status().isNotFound());
    }
}
