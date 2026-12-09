package school.sptech.nail_api.storage;

/** Representa o objeto salvo no bucket e sua URL pública de acesso. */
public final class StoredPhoto {
    private final String objectKey;
    private final String url;

    public StoredPhoto(String objectKey, String url) {
        this.objectKey = objectKey;
        this.url = url;
    }

    public String getObjectKey() {
        return objectKey;
    }

    public String getUrl() {
        return url;
    }
}
