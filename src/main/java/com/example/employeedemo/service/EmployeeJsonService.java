package com.example.employeedemo.service;

import com.example.employeedemo.model.Employee;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class EmployeeJsonService {

    private static final TypeReference<List<Employee>> EMPLOYEE_LIST = new TypeReference<>() {};

    private final File file;
    private final JsonMapper mapper = JsonMapper.builder().build();

    public EmployeeJsonService(@Value("${app.employees-file:employees.json}") String path) {
        this.file = new File(path);
    }

    @PostConstruct
    public void init() {
        if (!file.exists() || file.length() == 0) {
            File parent = file.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            writeAll(List.of(
                new Employee(1L, "Alice Johnson", "Software Engineer", "alice@example.com"),
                new Employee(2L, "Bob Smith", "Product Manager", "bob@example.com")
            ));
        }
    }

    public synchronized List<Employee> findAll() {
        // An absent or empty file is a valid "no employees yet" state, not an error.
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }
        List<Employee> employees = mapper.readValue(file, EMPLOYEE_LIST);
        return employees == null ? new ArrayList<>() : new ArrayList<>(employees);
    }

    public synchronized Optional<Employee> findById(Long id) {
        return findAll().stream()
            .filter(e -> Objects.equals(e.getId(), id))
            .findFirst();
    }

    public synchronized Employee create(Employee emp) {
        List<Employee> employees = findAll();
        emp.setId(nextId(employees));
        employees.add(emp);
        writeAll(employees);
        return emp;
    }

    /** Replaces the employee with {@code id} in place, or returns empty if no such employee exists. */
    public synchronized Optional<Employee> update(Long id, Employee emp) {
        List<Employee> employees = findAll();
        for (int i = 0; i < employees.size(); i++) {
            if (Objects.equals(employees.get(i).getId(), id)) {
                emp.setId(id);
                employees.set(i, emp);
                writeAll(employees);
                return Optional.of(emp);
            }
        }
        return Optional.empty();
    }

    /** @return true if an employee was removed, false if no employee had that id. */
    public synchronized boolean deleteById(Long id) {
        List<Employee> employees = findAll();
        if (!employees.removeIf(e -> Objects.equals(e.getId(), id))) {
            return false;
        }
        writeAll(employees);
        return true;
    }

    private static long nextId(List<Employee> employees) {
        return employees.stream()
            .map(Employee::getId)
            .filter(Objects::nonNull)
            .mapToLong(Long::longValue)
            .max()
            .orElse(0L) + 1;
    }

    private void writeAll(List<Employee> employees) {
        mapper.writerWithDefaultPrettyPrinter().writeValue(file, employees);
    }
}
