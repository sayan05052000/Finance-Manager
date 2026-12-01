package com.samiy.financemanager.data.model;

import com.google.gson.annotations.SerializedName;
import com.samiy.financemanager.core.CoreLoanLike;
import java.io.Serializable;

public class Loan implements Serializable, CoreLoanLike {
    @SerializedName("name")
    public String name = "";

    @SerializedName("outstanding")
    public double outstanding;

    @SerializedName("interestRate")
    public double interestRate;

    @SerializedName("isDebt")
    public boolean isDebt = true;

    public Loan() {}

    @Override
    public String getLoanName() {
        return name != null ? name : "";
    }

    @Override
    public double getLoanOutstanding() {
        return outstanding;
    }

    @Override
    public boolean getLoanIsDebt() {
        return isDebt;
    }
}
