package com.ex01.config;
import com.ex01.entity.Employee;
import com.ex01.entity.Role;
import com.ex01.repository.EmployeeRepository;
import com.ex01.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseGet(() -> roleRepository.save(Role.builder().name("ADMIN").build()));

        Role hrRole = roleRepository.findByName("HR")
                .orElseGet(() -> roleRepository.save(Role.builder().name("HR").build()));

        Role employeeRole = roleRepository.findByName("EMPLOYEE")
                .orElseGet(() -> roleRepository.save(Role.builder().name("EMPLOYEE").build()));

        employeeRepository.findByUsername("admin").orElseGet(() -> employeeRepository.save(
                Employee.builder()
                        .username("admin")
                        .password(passwordEncoder.encode("123456"))
                        .active(true)
                        .roles(Set.of(adminRole, hrRole, employeeRole))
                        .build()
        ));

        employeeRepository.findByUsername("hr").orElseGet(() -> employeeRepository.save(
                Employee.builder()
                        .username("hr")
                        .password(passwordEncoder.encode("123456"))
                        .active(true)
                        .roles(Set.of(hrRole, employeeRole))
                        .build()
        ));

        employeeRepository.findByUsername("employee").orElseGet(() -> employeeRepository.save(
                Employee.builder()
                        .username("employee")
                        .password(passwordEncoder.encode("123456"))
                        .active(true)
                        .roles(Set.of(employeeRole))
                        .build()
        ));
    }
}
