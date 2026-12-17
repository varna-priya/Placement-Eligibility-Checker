package com.placement.placementeligibilitychecker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.placement.placementeligibilitychecker.controller.ApplicationController;
import com.placement.placementeligibilitychecker.model.Company;
import com.placement.placementeligibilitychecker.model.Student;
import com.placement.placementeligibilitychecker.repository.ApplicationRepository;
import com.placement.placementeligibilitychecker.repository.CompanyRepository;
import com.placement.placementeligibilitychecker.repository.StudentRepository;
import com.placement.placementeligibilitychecker.service.ApplicationService;
import com.placement.placementeligibilitychecker.service.AtsService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.web.client.MockServerRestTemplateCustomizer;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AtsApplicationTests {
    private static final String MODEL_URL = "https://generativelanguage.googleapis.com/v1beta/models/"
            + "gemini-3.1-flash-lite:generateContent";

    @Mock private ApplicationRepository applications;
    @Mock private StudentRepository students;
    @Mock private CompanyRepository companies;
    @InjectMocks private ApplicationService applicationService;

    private final ObjectMapper json = new ObjectMapper();
    private MockRestServiceServer gemini;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        MockServerRestTemplateCustomizer customizer = new MockServerRestTemplateCustomizer();
        AtsService ats = new AtsService(new RestTemplateBuilder().customizers(customizer), json,
                "test-key", "gemini-3.1-flash-lite");
        gemini = customizer.getServer();
        ReflectionTestUtils.setField(applicationService, "atsService", ats);
        ApplicationController controller = new ApplicationController();
        ReflectionTestUtils.setField(controller, "service", applicationService);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(students.findById(1)).thenReturn(Optional.of(new Student()));
        when(companies.findById(2)).thenReturn(Optional.of(new Company()));
    }

    @Test
    void reportsSubmissionAfterSavingWhenEligibilityFlagPassesBelowScoreThreshold() throws Exception {
        respondWithEvaluation(42, true);

        apply().andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(42))
                .andExpect(jsonPath("$.submitted").value(true));

        verify(applications).save(any());
        gemini.verify();
    }

    @Test
    void reportsNoSubmissionWhenBothEligibilityChecksFail() throws Exception {
        respondWithEvaluation(42, false);

        apply().andExpect(status().isOk())
                .andExpect(jsonPath("$.submitted").value(false))
                .andExpect(jsonPath("$.missingKeywords[0]").value("SQL"));

        verify(applications, never()).save(any());
        gemini.verify();
    }

    @Test
    void reportsUnavailableAndDoesNotSaveWhenTheProviderFails() throws Exception {
        gemini.expect(requestTo(MODEL_URL)).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        apply().andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.submitted").value(false))
                .andExpect(jsonPath("$.score").doesNotExist());

        verify(applications, never()).save(any());
        gemini.verify();
    }

    @Test
    void rejectsAnOutOfRangeScoreEvenIfTheModelMarksTheCandidateEligible() throws Exception {
        respondWithEvaluation(101, true);

        apply().andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.submitted").value(false));

        verify(applications, never()).save(any());
        gemini.verify();
    }

    private void respondWithEvaluation(int score, boolean eligible) throws IOException {
        String evaluation = json.writeValueAsString(Map.of(
                "score", score, "eligible", eligible, "feedback", "Compare your projects with the role.",
                "missingKeywords", List.of("SQL"), "suggestions", List.of("Describe a database project."),
                "submitted", true));
        String response = json.writeValueAsString(Map.of("candidates", List.of(Map.of(
                "finishReason", "STOP", "content", Map.of("parts", List.of(Map.of("text", evaluation)))))));
        gemini.expect(requestTo(MODEL_URL)).andExpect(header("x-goog-api-key", "test-key"))
                .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));
    }

    private ResultActions apply() throws Exception {
        try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            pdf.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(pdf, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(48, 700);
                content.showText("Sample resume: Spring Boot project");
                content.endText();
            }
            pdf.save(bytes);
            MockMultipartFile file = new MockMultipartFile("file", "sample.pdf",
                    MediaType.APPLICATION_PDF_VALUE, bytes.toByteArray());
            return mvc.perform(multipart("/applications/1/2/applyWithAts").file(file));
        }
    }
}
