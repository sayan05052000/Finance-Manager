package com.samiy.financemanager.data.model;

import com.google.gson.annotations.SerializedName;
import com.samiy.financemanager.core.CoreAccountLike;
import java.io.Serializable;

public class Account implements Serializable, CoreAccountLike {
    @SerializedName("name")
    public String name = "";

    @SerializedName("currentBalance")
    public double currentBalance;

    public Account() {}

    @Override
    public String getAccountName() {
        return name != null ? name : "";
    }

    @Override
    public double getAccountBalance() {
        return currentBalance;
    }
}
