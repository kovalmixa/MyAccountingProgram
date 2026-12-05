package MyAccountingProgram.handlers;

import MyAccountingProgram.database.TransactionController;
import MyAccountingProgram.database.TransactionTypeController;

public final class AppContext {
    private static final AppContext INSTANCE = new AppContext();

    private final TransactionController transactions = new TransactionController();
    private final TransactionTypeController types = new TransactionTypeController();

    private AppContext() {}

    public static AppContext getInstance() {
        return INSTANCE;
    }

    public TransactionController transactions() {
        return transactions;
    }

    public TransactionTypeController types() {
        return types;
    }
}
