package io.github.georgerankin.sis;

class TypeDerivator {

    String derive(TransferCheck transferCheck, CategorySuggestion categorySuggestion) {     
        if (transferCheck.isInternalTransfer() && isSavingsAccount(transferCheck.matchedAccount())) {
            return "savings";
        }
        
        if (transferCheck.isInternalTransfer()) {
            return null;
        }
        return categorySuggestion.categoryType();
    }

    private boolean isSavingsAccount(BankAccount matchedAccount) {
        String accountType = matchedAccount.accountType();
        return accountType != null && (Helpers.normalizeText(accountType).equals("savings"));
    }
}

