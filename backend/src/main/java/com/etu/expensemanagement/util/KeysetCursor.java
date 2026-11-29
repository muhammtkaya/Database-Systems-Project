package com.etu.expensemanagement.util;

import com.etu.expensemanagement.exception.BadRequestException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;

/**
 * The position of the last row returned on a page, used to continue keyset pagination.
 * Sorting is {@code (date DESC, expense_id DESC)}, so the next page is everything strictly
 * "before" this point: {@code (date, expense_id) < (this.date, this.expenseId)}.
 *
 * <p>Serialized as an opaque base64url token {@code "<epochMillis>_<expenseId>"} so clients
 * treat it as a black box rather than guessing offsets.
 */
public record KeysetCursor(OffsetDateTime date, int expenseId) {

    public String encode() {
        String raw = date.toInstant().toEpochMilli() + "_" + expenseId;
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    /** Decodes a token produced by {@link #encode()}; a malformed token is a client error (400). */
    public static KeysetCursor decode(String token) {
        try {
            String raw = new String(Base64.getUrlDecoder().decode(token), StandardCharsets.UTF_8);
            int sep = raw.indexOf('_');
            if (sep <= 0) {
                throw new IllegalArgumentException("missing separator");
            }
            long millis = Long.parseLong(raw.substring(0, sep));
            int id = Integer.parseInt(raw.substring(sep + 1));
            OffsetDateTime date = OffsetDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneOffset.UTC);
            return new KeysetCursor(date, id);
        } catch (RuntimeException e) {
            throw new BadRequestException("Invalid cursor");
        }
    }
}
