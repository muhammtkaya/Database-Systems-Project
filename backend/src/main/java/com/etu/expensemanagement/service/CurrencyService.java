package com.etu.expensemanagement.service;

import com.etu.expensemanagement.dto.response.CurrencyResponse;
import com.etu.expensemanagement.repository.CurrencyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CurrencyService {

    private final CurrencyRepository currencies;

    public CurrencyService(CurrencyRepository currencies) {
        this.currencies = currencies;
    }

    @Transactional(readOnly = true)
    public List<CurrencyResponse> listCurrencies() {
        return currencies.findAllOrderById().stream()
                .map(c -> new CurrencyResponse(c.currencyId(), c.name(), c.decimalName()))
                .toList();
    }
}