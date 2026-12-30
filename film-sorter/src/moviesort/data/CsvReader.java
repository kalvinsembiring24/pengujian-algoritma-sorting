package moviesort.data;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;


public class CsvReader implements Closeable {

    private final BufferedReader in;

    public CsvReader(Reader reader) {
        this.in = new BufferedReader(reader, 1 << 16);
    }

   
    public List<String> readRecord() throws IOException {
        int c = in.read();
        if (c == -1) return null;

        List<String> fields = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean quoted = false;

        while (c != -1) {
            char ch = (char) c;
            if (quoted) {
                if (ch == '"') {
                    in.mark(1);
                    int next = in.read();
                    if (next == '"') {            // "" -> "
                        sb.append('"');
                    } else {                      // kutip penutup
                        quoted = false;
                        if (next != -1) in.reset();
                    }
                } else {
                    sb.append(ch);
                }
            } else if (ch == '"') {
                quoted = true;
            } else if (ch == ',') {
                fields.add(sb.toString());
                sb.setLength(0);
            } else if (ch == '\n') {
                break;
            } else if (ch != '\r') {
                sb.append(ch);
            }
            c = in.read();
        }
        fields.add(sb.toString());
        return fields;
    }

    @Override
    public void close() throws IOException {
        in.close();
    }
}
