package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.response.RoleResponse;
import com.etu.expensemanagement.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoleService {

    private final RoleRepository roles;

    public RoleService(RoleRepository roles) {
        this.roles = roles;
    }

    /** All roles, lowest id first. Used to populate the "add employee" role picker. */
    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roles.findAllOrderById().stream()
                .map(r -> new RoleResponse(r.roleId(), r.name(), r.description()))
                .toList();
    }
}
