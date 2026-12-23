package com.cachesweep.cleaner.shizuku;

interface ICacheTrimService {
    // Reserved Shizuku UserService destroy transaction code (must stay 16777114).
    void destroy() = 16777114;

    // Runs Android's built-in `pm trim-caches` under Shizuku shell/root UID. Returns 0 on success.
    int trimAllCaches() = 1;
}
