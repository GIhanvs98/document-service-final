package lk.gihanvs.knowledge.document.service;

import org.springframework.web.multipart.MultipartFile;
import java.nio.file.Path;

/**
 * Service contract for persistent file storage operations.
 */
public interface FileStorageService {

    String store(MultipartFile file, String targetFilename);

    Path load(String filename);

    byte[] readBytes(String filename);

    void delete(String filename);
}
