package com.example.employeedemo.controller;

import com.example.employeedemo.exception.EmployeeNotFoundException;
import com.example.employeedemo.model.Employee;
import com.example.employeedemo.service.EmployeeJsonService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeJsonService service;

    public EmployeeController(EmployeeJsonService service) {
        this.service = service;
    }

    @GetMapping
    public List<Employee> getAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Employee getById(@PathVariable Long id) {
        return service.findById(id).orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    @PostMapping
    public ResponseEntity<Employee> create(@Valid @RequestBody Employee employee,
                                           UriComponentsBuilder uriBuilder) {
        employee.setId(null);
        Employee created = service.create(employee);
        return ResponseEntity
            .created(uriBuilder.path("/api/employees/{id}").buildAndExpand(created.getId()).toUri())
            .body(created);
    }

    @PutMapping("/{id}")
    public Employee update(@PathVariable Long id, @Valid @RequestBody Employee employee) {
        return service.update(id, employee).orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!service.deleteById(id)) {
            throw new EmployeeNotFoundException(id);
        }
        return ResponseEntity.noContent().build();
    }
}
