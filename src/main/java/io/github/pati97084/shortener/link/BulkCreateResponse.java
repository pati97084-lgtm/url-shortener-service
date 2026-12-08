package io.github.pati97084.shortener.link;

import java.util.List;

/**
 * Result of a bulk import. Items are processed independently, so one bad row does not
 * stop the others; each result carries either the created link or the reason it failed.
 */
public record BulkCreateResponse(int created, int failed, List<Item> results) {

    public record Item(int index, LinkResponse link, String error) {

        static Item success(int index, LinkResponse link) {
            return new Item(index, link, null);
        }

        static Item failure(int index, String error) {
            return new Item(index, null, error);
        }
    }

    static BulkCreateResponse of(List<Item> results) {
        int created = (int) results.stream().filter(item -> item.link() != null).count();
        return new BulkCreateResponse(created, results.size() - created, results);
    }
}
