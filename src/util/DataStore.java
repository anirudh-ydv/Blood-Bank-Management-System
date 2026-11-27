package util;

import java.io.*;

/** Saves and loads serializable objects to files in the data/ folder. */
public final class DataStore {
    public static final String DIR = "data";

    private DataStore() { }

    public static void save(String fileName, Serializable obj) throws IOException {
        File dir = new File(DIR);
        if (!dir.exists()) dir.mkdirs();
        try (ObjectOutputStream out = new ObjectOutputStream(
                new FileOutputStream(new File(dir, fileName)))) {
            out.writeObject(obj);
        }
    }

    /** Returns null when the file does not exist yet. */
    @SuppressWarnings("unchecked")
    public static <T> T load(String fileName) throws IOException, ClassNotFoundException {
        File f = new File(DIR, fileName);
        if (!f.exists()) return null;
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(f))) {
            return (T) in.readObject();
        }
    }
}
