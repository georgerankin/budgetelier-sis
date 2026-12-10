package io.github.georgerankin.sis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TypeDerivatorTest {

        private final TypeDerivator typeDerivator = new TypeDerivator();
        private static final TransferCheck NOT_INTERNAL = new TransferCheck(false, null, null);

    @ParameterizedTest
    @ValueSource(strings = {"income", "expenses", "savings"})
    void deriveReturnsMatchingTypeToCategory(String type) {

        CategorySuggestion suggestion = new CategorySuggestion(4L, "rent", type, "landlord");

        String result = typeDerivator.derive(NOT_INTERNAL, suggestion);

        assertEquals(type, result);
    }

    @Test
    void deriveReturnsNullWhenCategoryIsUncategorized() {

        CategorySuggestion uncategorized = new CategorySuggestion(null, "Uncategorized", null, null);

        String result = typeDerivator.derive(NOT_INTERNAL, uncategorized);

        assertNull(result);
    }

    @Test 
    void deriveReturnsSavingsWhenTransferIsToSavingsAccount(){
        
        BankAccount savingsAccount = new BankAccount(1L, "Holiday Savings", "savings", "DE00000000000000000002");

        TransferCheck transferCheck = new TransferCheck(true, "Partner name matches one of your accounts", savingsAccount);

        CategorySuggestion suggestion = new CategorySuggestion(4L, "rent", "expenses", "landlord");
        
        String result = typeDerivator.derive(transferCheck, suggestion);
        
        assertEquals("savings", result);
    }

    @Test 
    void deriveReturnsNullWhenTransferIsToNonSavingsAccount(){
        
        BankAccount checkingAccount = new BankAccount(2L, "Main Account", "checking", "DE00000000000000000001");

        TransferCheck transferCheck = new TransferCheck(true, "Partner name matches one of your accounts", checkingAccount);

        CategorySuggestion suggestion = new CategorySuggestion(4L, "rent", "expenses", "landlord");
        
        String result = typeDerivator.derive(transferCheck, suggestion);
        
        assertNull(result);
    }
    
    @ParameterizedTest
    @ValueSource(strings = {"Savings", "SAVINGS", " savings "}) 
    void deriveReturnsSavingsWhenSavingsAccountHasInconsistentNaming(String accountType) {
        
        BankAccount savingsAccount = new BankAccount(1L, "Holiday Savings", accountType, "DE00000000000000000002");

        TransferCheck transferCheck = new TransferCheck(true, "Partner name matches one of your accounts", savingsAccount);

        CategorySuggestion suggestion = new CategorySuggestion(4L, "rent", "expenses", "landlord");
        
        String result = typeDerivator.derive(transferCheck, suggestion);
        
        assertEquals("savings", result);
    }

    @ParameterizedTest 
    @NullAndEmptySource 
    @ValueSource(strings = {"   "})
    void deriveReturnsNullWhenAccountTypeIsMissing(String accountType) {
        
        BankAccount account = new BankAccount(1L, "Holiday Savings", accountType, "DE00000000000000000002");

        TransferCheck transferCheck = new TransferCheck(true, "Partner name matches one of your accounts", account);

        CategorySuggestion suggestion = new CategorySuggestion(4L, "rent", "expenses", "landlord");
        
        String result = typeDerivator.derive(transferCheck, suggestion);
        
        assertNull(result);
    }

}
