package com.zurrtum.create.client.content.equipment.clipboard;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.util.Util;

import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Cursor, selection and system clipboard handling for text that is stored elsewhere.
 */
public class ClipboardTextEditor {
    private final Supplier<String> text;
    private final Consumer<String> setText;
    private final Predicate<String> validator;
    private int cursor;
    private int anchor;

    public ClipboardTextEditor(Supplier<String> text, Consumer<String> setText, Predicate<String> validator) {
        this.text = text;
        this.setText = setText;
        this.validator = validator;
        setCursorToEnd();
    }

    public int getCursorPos() {
        return cursor;
    }

    public int getSelectionPos() {
        return anchor;
    }

    public boolean isSelecting() {
        return cursor != anchor;
    }

    public void setCursorToEnd() {
        cursor = anchor = text.get().length();
    }

    public void setCursorPos(int position, boolean selecting) {
        cursor = Math.clamp(position, 0, text.get().length());
        if (!selecting) {
            anchor = cursor;
        }
    }

    public void setSelectionRange(int cursorPos, int selectionPos) {
        int length = text.get().length();
        cursor = Math.clamp(cursorPos, 0, length);
        anchor = Math.clamp(selectionPos, 0, length);
    }

    public void selectAll() {
        anchor = 0;
        cursor = text.get().length();
    }

    public void moveByChars(int count, boolean selecting) {
        setCursorPos(Util.offsetByCodepoints(text.get(), cursor, count), selecting);
    }

    public void moveByWords(int count) {
        moveByWords(count, false);
    }

    public void moveByWords(int count, boolean selecting) {
        setCursorPos(StringSplitter.getWordPosition(text.get(), count, cursor, true), selecting);
    }

    public void insertText(String inserted) {
        String current = text.get();
        int start = Math.min(selectionStart(), current.length());
        int end = Math.min(selectionEnd(), current.length());
        String updated = current.substring(0, start) + inserted + current.substring(end);
        if (validator.test(updated)) {
            setText.accept(updated);
            cursor = anchor = start + inserted.length();
        }
    }

    public void removeCharsFromCursor(int count) {
        if (isSelecting()) {
            deleteRange(selectionStart(), selectionEnd());
            return;
        }
        int other = Util.offsetByCodepoints(text.get(), cursor, count);
        deleteRange(Math.min(cursor, other), Math.max(cursor, other));
    }

    public void copy() {
        writeSystemClipboard(text.get().substring(selectionStart(), selectionEnd()));
    }

    public void cut() {
        copy();
        deleteRange(selectionStart(), selectionEnd());
    }

    public void paste() {
        insertText(readSystemClipboard());
    }

    private int selectionStart() {
        return Math.min(cursor, anchor);
    }

    private int selectionEnd() {
        return Math.max(cursor, anchor);
    }

    private void deleteRange(int start, int end) {
        if (start == end) {
            return;
        }
        String current = text.get();
        setText.accept(current.substring(0, start) + current.substring(end));
        cursor = anchor = start;
    }

    private static String readSystemClipboard() {
        String contents = Minecraft.getInstance().keyboardHandler.getClipboard().replace("\r", "");
        return ChatFormatting.stripFormatting(contents);
    }

    private static void writeSystemClipboard(String contents) {
        Minecraft.getInstance().keyboardHandler.setClipboard(contents);
    }
}
