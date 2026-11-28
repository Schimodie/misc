package org.schimodie.albums_to_listen_to.database;

public enum StorageFolder {
    ALBUMS("albums"),
    FILTERED_ALBUMS("filtered-albums"),
    HTML("html");

    private final String directoryName;

    StorageFolder(String directoryName) {
        this.directoryName = directoryName;
    }

    String directoryName() {
        return directoryName;
    }
}
