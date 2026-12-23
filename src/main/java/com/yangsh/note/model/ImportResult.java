package com.yangsh.note.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ImportResult {

    private int imported;
    private int skipped;
    private final List<String> messages = new ArrayList<>();

    public void imported() {
        this.imported++;
    }

    public void skipped(String reason) {
        this.skipped++;
        this.messages.add(reason);
    }
}
