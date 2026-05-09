package com.skillshare.utils;

public interface ILock {




    boolean tryLock(Long timeoutSec);

    void unLock();
}
