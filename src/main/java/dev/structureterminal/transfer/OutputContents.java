package dev.structureterminal.transfer;

import appeng.api.storage.IMEInventory;
import appeng.api.storage.data.IAEStack;

public interface OutputContents<T extends IAEStack<T>> {

    IMEInventory<T> hn$localCell();

    T hn$removeCached(T request);
}
