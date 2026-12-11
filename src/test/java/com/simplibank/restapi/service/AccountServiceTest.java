package com.simplibank.restapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.simplibank.restapi.entity.Account;
import com.simplibank.restapi.entity.Transaction;
import com.simplibank.restapi.exception.AccountNotFoundException;
import com.simplibank.restapi.exception.InsufficientFundsException;
import com.simplibank.restapi.exception.InvalidPinException;
import com.simplibank.restapi.repository.AccountRepository;
import com.simplibank.restapi.repository.TransactionRepository;
import com.simplibank.restapi.util.PinHasher;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private AccountService service;

    private Account account(String number, String balance, String pin) {
        return new Account(number, "Test User", new BigDecimal(balance), PinHasher.hash(pin));
    }

    @Test
    void deposit_increasesBalanceAndLogsTransaction() {
        when(accountRepository.findById("A1")).thenReturn(Optional.of(account("A1", "1000", "1234")));

        Account result = service.deposit("A1", new BigDecimal("500"));

        assertThat(result.getBalance()).isEqualByComparingTo("1500");
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void deposit_rejectsNegativeAmount() {
        assertThatThrownBy(() -> service.deposit("A1", new BigDecimal("-5")))
                .isInstanceOf(IllegalArgumentException.class);
        verify(accountRepository, never()).save(any());
    }

    @Test
    void withdraw_withCorrectPin_reducesBalance() {
        when(accountRepository.findById("A1")).thenReturn(Optional.of(account("A1", "1000", "1234")));

        Account result = service.withdraw("A1", new BigDecimal("200"), "1234");

        assertThat(result.getBalance()).isEqualByComparingTo("800");
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void withdraw_withWrongPin_isRejectedAndNothingSaved() {
        when(accountRepository.findById("A1")).thenReturn(Optional.of(account("A1", "1000", "1234")));

        assertThatThrownBy(() -> service.withdraw("A1", new BigDecimal("200"), "9999"))
                .isInstanceOf(InvalidPinException.class);
        verify(accountRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void withdraw_moreThanBalance_throwsInsufficientFunds() {
        when(accountRepository.findById("A1")).thenReturn(Optional.of(account("A1", "100", "1234")));

        assertThatThrownBy(() -> service.withdraw("A1", new BigDecimal("500"), "1234"))
                .isInstanceOf(InsufficientFundsException.class);
        verify(accountRepository, never()).save(any());
    }

    @Test
    void transfer_movesMoneyBetweenAccounts() {
        Account from = account("A1", "1000", "1234");
        Account to = account("A2", "200", "4321");
        when(accountRepository.findById("A1")).thenReturn(Optional.of(from));
        when(accountRepository.findById("A2")).thenReturn(Optional.of(to));

        service.transfer("A1", "A2", new BigDecimal("300"), "1234");

        assertThat(from.getBalance()).isEqualByComparingTo("700");
        assertThat(to.getBalance()).isEqualByComparingTo("500");
        verify(transactionRepository, times(2)).save(any(Transaction.class));
    }

    @Test
    void transfer_toSameAccount_isRejected() {
        assertThatThrownBy(() -> service.transfer("A1", "A1", new BigDecimal("10"), "1234"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getAccount_unknownNumber_throwsNotFound() {
        when(accountRepository.findById("X")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAccount("X"))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void createAccount_withShortPin_isRejected() {
        assertThatThrownBy(() -> service.createAccount("Asha", "12", new BigDecimal("100")))
                .isInstanceOf(IllegalArgumentException.class);
        verify(accountRepository, never()).save(any());
    }
}
