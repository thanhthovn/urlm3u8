package vn.url24p24.m3u8;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.StringReader;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Tv360Reference {
    private static final List<String> HEADER =
        Arrays.asList("name", "tvg-id", "url360", "urlfpt", "urlvtv", "urllocal", "urlhash");
    private static final List<String> HEADER_WITHOUT_FPT =
        Arrays.asList("name", "tvg-id", "url360", "urlvtv", "urllocal", "urlhash");
    private static final List<String> HEADER_WITHOUT_TVG_ID =
        Arrays.asList("name", "url360", "urlvtv", "urllocal", "urlhash");
    private static final List<String> HEADER_WITH_ID =
        Arrays.asList("id", "name", "url360", "urlvtv", "urllocal", "urlhash");
    private static final List<String> ID_FIRST_HEADER = Arrays.asList("id", "name", "url");
    private static final List<String> LEGACY_HEADER = Arrays.asList("name", "id", "url");
    private static final Pattern ID = Pattern.compile("[1-9][0-9]*");
    // TV360 currently exposes both numeric pages (/tv/151?ch=151) and
    // slug pages (/tv/an-vien-hd?ch=151). Keep both forms so a valid slug
    // is not silently discarded from idkey.tsv.
    private static final Pattern PAGE = Pattern.compile(
        "https://tv360\\.vn/tv/([^/?#]+)\\?ch=([1-9][0-9]*)",
        Pattern.CASE_INSENSITIVE);

    private Tv360Reference() {}

    static Tv360ChannelIndex loadIndex() throws IOException {
        return parse(GitHubPlaylist.loadChannelReference());
    }

    static Tv360ChannelIndex parse(String text) throws IOException {
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        Map<String, List<String>> preferredPages = new LinkedHashMap<>();
        Map<String, Set<String>> tvgIdsByChannel = new LinkedHashMap<>();
        Map<String, Integer> orders = new LinkedHashMap<>();
        try (PushbackReader reader = new PushbackReader(new StringReader(text))) {
            List<String> header = readRow(reader, 1, HEADER.size());
            if (header == null) {
                throw new IOException("Tệp idkey.tsv đang trống.");
            }
            if (!HEADER.equals(header) && !HEADER_WITHOUT_FPT.equals(header)
                && !HEADER_WITHOUT_TVG_ID.equals(header) && !HEADER_WITH_ID.equals(header)
                && !ID_FIRST_HEADER.equals(header) && !LEGACY_HEADER.equals(header)) {
                throw new IOException("Tệp idkey.tsv cần có tiêu đề name, tvg-id, url360, urlfpt, urlvtv, urllocal, urlhash "
                    + "hoặc một trong các định dạng cũ.");
            }
            int idColumn = header.indexOf("id");
            int nameColumn = header.indexOf("name");
            int tvgIdColumn = header.indexOf("tvg-id");
            int[] sourceColumns = {
                header.indexOf(header.contains("url360") ? "url360" : "url"),
                header.indexOf("urlfpt"),
                header.indexOf("urlvtv"),
                header.indexOf("urllocal"),
                header.indexOf("urlhash"),
            };
            int rowNumber = 2;
            int channelOrder = 1;
            List<String> row;
            while ((row = readRow(reader, rowNumber, header.size())) != null) {
                int currentRow = rowNumber++;
                if (row.size() == 1 && row.get(0).trim().isEmpty()) {
                    continue;
                }
                if (row.size() != header.size()) {
                    throw invalidRow(currentRow);
                }
                if (isBlankRow(row)) {
                    continue;
                }
                String key = PlaylistMaintenance.channelKey(row.get(nameColumn));
                String tvgId = tvgIdColumn < 0 ? "" : Tv360ChannelIndex.normalizeTvgId(row.get(tvgIdColumn));
                if (key.isEmpty() && !tvgId.isEmpty()) {
                    key = "tvg-id:" + tvgId;
                }
                String id = idColumn < 0 ? null : row.get(idColumn).trim();
                if (key.isEmpty() || (id != null && !ID.matcher(id).matches())) {
                    throw invalidRow(currentRow);
                }
                preferredPages.putIfAbsent(key, sources(row, sourceColumns, id, currentRow));
                orders.putIfAbsent(key, channelOrder);
                channelOrder++;
                if (!tvgId.isEmpty()) {
                    tvgIdsByChannel.computeIfAbsent(key, unused -> new HashSet<>()).add(tvgId);
                }
            }
        }
        if (preferredPages.isEmpty()) {
            throw new IOException("Tệp idkey.tsv chưa có kênh.");
        }
        return new Tv360ChannelIndex(preferredPages, tvgIdsByChannel, orders);
    }

    private static List<String> sources(List<String> row, int[] sourceColumns, String id, int rowNumber)
        throws IOException {
        String tv360 = row.get(sourceColumns[0]).trim();
        if (!tv360.isEmpty()) {
            Matcher page = PAGE.matcher(tv360);
            boolean numericPageMatchesId = page.matches()
                && (page.group(1).matches("[1-9][0-9]*")
                    ? page.group(1).equals(id == null ? page.group(2) : id)
                    : true);
            if (!numericPageMatchesId) {
                if (row.size() == LEGACY_HEADER.size()) {
                    throw invalidRow(rowNumber);
                }
                tv360 = "";
            }
        }

        List<String> pages = new ArrayList<>(sourceColumns.length);
        pages.add(tv360);
        for (int index = 1; index < sourceColumns.length; index++) {
            int column = sourceColumns[index];
            String url = column >= 0 ? row.get(column).trim() : "";
            pages.add(isHttpUrl(url) ? url : "");
        }
        return Collections.unmodifiableList(pages);
    }

    private static boolean isBlankRow(List<String> row) {
        for (String value : row) {
            if (!value.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isHttpUrl(String value) {
        try {
            URI url = URI.create(value);
            return url.getHost() != null
                && ("http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme()));
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static List<String> readRow(PushbackReader reader, int rowNumber, int maxColumns) throws IOException {
        int next = reader.read();
        if (next == -1) {
            return null;
        }
        List<String> fields = new ArrayList<>(maxColumns);
        while (true) {
            StringBuilder field = new StringBuilder();
            if (next == '"') {
                readQuotedField(reader, field, rowNumber);
                next = reader.read();
            } else {
                while (!isFieldEnd(next)) {
                    if (next == '"') {
                        throw invalidRow(rowNumber);
                    }
                    field.append((char) next);
                    next = reader.read();
                }
            }
            if (!isFieldEnd(next)) {
                throw invalidRow(rowNumber);
            }
            fields.add(field.toString());
            if (next != '\t') {
                if (next == '\r') {
                    int following = reader.read();
                    if (following != -1 && following != '\n') {
                        reader.unread(following);
                    }
                }
                return fields;
            }
            if (fields.size() == maxColumns) {
                throw invalidRow(rowNumber);
            }
            next = reader.read();
        }
    }

    private static void readQuotedField(PushbackReader reader, StringBuilder field, int rowNumber) throws IOException {
        int next;
        while ((next = reader.read()) != -1) {
            if (next == '"') {
                int following = reader.read();
                if (following != '"') {
                    if (following != -1) {
                        reader.unread(following);
                    }
                    return;
                }
            }
            field.append((char) next);
        }
        throw invalidRow(rowNumber);
    }

    private static boolean isFieldEnd(int character) {
        return character == -1 || character == '\t' || character == '\r' || character == '\n';
    }

    private static IOException invalidRow(int rowNumber) {
        return new IOException("Tệp idkey.tsv sai định dạng ở bản ghi " + rowNumber + ".");
    }
}
