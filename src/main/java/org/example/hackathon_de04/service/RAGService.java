package org.example.hackathon_de04.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class RAGService {

    /**
     * CHIEN LUOC CHUNKING
     * File PDF "De04_GoalZone_ThongTin.pdf" la tai lieu ngan co cau truc ro rang gom 6 muc danh so:
     *   1. Thong tin chung
     *   2. Gio hoat dong
     *   3. Chinh sach dat san & huy san
     *   4. Bang gia tham khao
     *   5. Phuong thuc thanh toan
     *   6. Cau hoi thuong gap (FAQ)
     *
     * => Chunking theo NGU NGHIA (theo muc/doan):
     *   - Tach van ban trich xuat tu PDF tai cac header dang "N. Ten muc" bang regex "(?m)(?=^\\d+\\.\\s)".
     *   - Moi chunk dai dien cho DUNG MOT chu de -> similarity search chinh xac, khong tron lan thong tin.
     *   - Cac muc co dung luong nho duoc giu nguyen; muc nao vuot gioi han se duoc cat tiep bang
     *     TokenTextSplitter.
     *
     * KICH THUOC CHUNK DA CHON:
     *   - Toi da ~400 token, overlap ~60 token (token-based, thong so builder ben duoi).
     *   - 400 token du lon de chua tron ven mot muc van ban, du nho de embedding giu duoc y chinh.
     */
    private static final String PDF_RESOURCE = "De04_GoalZone_ThongTin.pdf";
    private static final String METADATA_KEY_INGESTED = "ingested_from_goalzone_pdf";
    private static final int DEFAULT_CHUNK_SIZE = 400;
    private static final int MIN_CHUNK_SIZE_CHARS = 100;
    private static final int MIN_CHUNK_LENGTH_TO_EMBED = 10;
    private static final int MAX_NUM_CHUNKS = 10000;
    private static final int CHUNK_OVERLAP = 60;

    private final VectorStore vectorStore;
    private final JdbcTemplate jdbcTemplate;

    /**
     * Nho toan bo chunk tu file PDF vao bang vector_store (Supabase).
     * Chi chay mot lan: neu bang da co du lieu thi tu choi de tranh nap trung.
     *
     * @return thong bao ket qua
     */
    public String ingestSportsComplexInfo() {
        if (countVectorStore() > 0) {
            log.info("Vector store da co du lieu ({} rows). Bo qua ingest de tranh trung lap.", countVectorStore());
            return "Vector store da co du lieu (" + countVectorStore() + " rows). Bo qua ingest de tranh trung lap.";
        }

        try {
            List<Document> documents = readPdfDocuments();
            List<Document> chunks = chunkDocuments(documents);
            vectorStore.add(chunks);
            log.info("Ingest thanh cong {} chunks vao bang vector_store.", chunks.size());
            return "Ingest thanh cong " + chunks.size() + " chunks vao bang vector_store.";
        } catch (Exception e) {
            log.warn("Ingest chua chay duoc: {}. Kiem tra OPENAI_API_KEY / openai.api-key co hop le khong.", e.getMessage());
            return "Ingest chua chay duoc: " + e.getMessage() + ". Vui long kiem tra API key cua OpenRouter.";
        }
    }

    /**
     * Doc noi dung PDF trong src/main/resources bang TikaDocumentReader.
     */
    private List<Document> readPdfDocuments() {
        TikaDocumentReader reader = new TikaDocumentReader(new ClassPathResource(PDF_RESOURCE));
        return reader.get();
    }

    /**
     * Chunking theo muc (semantic) + TokenTextSplitter lam buoc cat phong thu.
     */
    private List<Document> chunkDocuments(List<Document> documents) {
        List<Document> chunks = new ArrayList<>();
        TokenTextSplitter tokenSplitter = new TokenTextSplitter(
                DEFAULT_CHUNK_SIZE,
                MIN_CHUNK_SIZE_CHARS,
                MIN_CHUNK_LENGTH_TO_EMBED,
                MAX_NUM_CHUNKS,
                true,
                List.of('\n', ' ', '.', ',')
        );

        for (Document document : documents) {
            String fullText = document.getText();
            String[] sections = fullText.split("(?m)(?=^\\d+\\.\\s)");

            for (String section : sections) {
                String trimmed = section.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                Document sectionDoc = new Document(trimmed, Map.of(METADATA_KEY_INGESTED, "true"));
                if (trimmed.split("\\s+").length > DEFAULT_CHUNK_SIZE) {
                    chunks.addAll(tokenSplitter.split(sectionDoc));
                } else {
                    chunks.add(sectionDoc);
                }
            }
        }
        return chunks;
    }

    /**
     * Dem so dong hien co trong bang vector_store (bang mac dinh cua Spring AI PGVector).
     */
    public int countVectorStore() {
        Integer count = jdbcTemplate.queryForObject("SELECT count(*) FROM vector_store", Integer.class);
        return count == null ? 0 : count;
    }
}
