package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.response.VendorResponse;
import com.etu.expensemanagement.repository.VendorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VendorService {

    /** Safety cap on how many vendors one request can return (dropdown should search, not dump). */
    static final int VENDOR_LIMIT = 200;

    private final VendorRepository vendors;

    public VendorService(VendorRepository vendors) {
        this.vendors = vendors;
    }

    @Transactional(readOnly = true)
    public List<VendorResponse> listVendors(String q) {
        return vendors.search(q, VENDOR_LIMIT).stream()
                .map(v -> new VendorResponse(v.vendorId(), v.name()))
                .toList();
    }
}