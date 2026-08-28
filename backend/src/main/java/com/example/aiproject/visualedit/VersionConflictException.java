package com.example.aiproject.visualedit;

public class VersionConflictException extends RuntimeException {

    public VersionConflictException() {
        super("版本已变更，请刷新后重试");
    }
}
