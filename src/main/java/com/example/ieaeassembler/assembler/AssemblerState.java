package com.example.ieaeassembler.assembler;

public enum AssemblerState {
    IDLE,
    VALIDATE_PATTERN,
    RESOLVE_BLUEPRINT,
    CHECK_MACHINE,
    SWITCH_BLUEPRINT,
    SELECT_RECIPE,
    PUSH_INPUT,
    WAIT_START,
    WAIT_FINISH,
    ROLLBACK,
    RELEASE_LOCK,
    ERROR
}
