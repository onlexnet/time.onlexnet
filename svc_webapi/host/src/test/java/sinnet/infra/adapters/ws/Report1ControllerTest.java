package sinnet.infra.adapters.ws;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import sinnet.app.flow.reports.Report1Flow;
import sinnet.app.flow.request.UsersSearchResult;
import sinnet.app.ports.out.CustomersPortOut;
import sinnet.app.ports.out.Report1FunctionOutPort;
import sinnet.app.ports.out.Report1FunctionOutPort.ReportLink;
import sinnet.app.ports.out.TimeentriesPortOut;
import sinnet.app.ports.out.UsersServicePortOut;
import sinnet.domain.models.EntityId;
import sinnet.domain.models.TimeEntry;
import sinnet.infra.Program;
import sinnet.report1.grpc.ActivityDetails;
import sinnet.report1.grpc.CustomerDetails;
import sinnet.report1.grpc.ReportRequest;
import sinnet.report1.grpc.ReportRequests;
import sinnet.reports.grpc.Date;

@SpringBootTest(classes = Program.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Report1ControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private TimeentriesPortOut timeentries;

  @MockitoBean
  private CustomersPortOut customers;

  @MockitoBean
  private Report1FunctionOutPort reportFunction;

  @MockitoBean
  private UsersServicePortOut users;

  @Test
  void legacyMonthlyReportRouteIsNotServed() throws Exception {
    mockMvc.perform(get("/api/raporty/klienci/{projectId}/2024/2", UUID.randomUUID()))
        .andExpect(status().isNotFound());
  }

  @Test
  void monthlyReportAssemblesSelectedMonthAndReturnsFunctionLink() throws Exception {
    var projectId = UUID.randomUUID();
    var customerId = UUID.randomUUID().toString();
    var operatorEmail = "operator@example.com";
    var entry = new TimeEntry(
        new EntityId(UUID.randomUUID(), projectId, 1),
        customerId, "Test action", 100, 120, operatorEmail, operatorEmail, LocalDate.of(2024, 2, 29));
    var link = new ReportLink(
        "https://stub.blob.core.windows.net/reports/report1/stub.zip?sig=stub",
        Instant.parse("2026-01-01T00:00:00Z"));

    when(timeentries.searchInternal(projectId, LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 29)))
        .thenReturn(List.of(entry));
    when(customers.customerList(eq(projectId.toString()), anyString(), any()))
        .thenReturn(List.of(new Report1Flow.CustomerModel(customerId, "Test Customer", "Test City", "Test Address")));
    when(users.search(eq(projectId), any()))
        .thenReturn(new UsersSearchResult(List.of(new UsersSearchResult.Item(operatorEmail, "id-1", "Test User"))));
    when(reportFunction.producePack(any(ReportRequests.class), eq("report 2024-2.zip")))
        .thenReturn(link);

    mockMvc.perform(get("/api/raporty/klienci-fun/{projectId}/2024/2", projectId))
        .andExpect(status().isOk())
        .andExpect(content().contentType("application/json"))
        .andExpect(jsonPath("$.url").value(link.url()))
        .andExpect(jsonPath("$.expires_at").value(link.expiresAt().toString()));

    var request = ArgumentCaptor.forClass(ReportRequests.class);
    verify(reportFunction).producePack(request.capture(), eq("report 2024-2.zip"));
    var expected = ReportRequests.newBuilder().addItems(ReportRequest.newBuilder()
        .setCustomer(CustomerDetails.newBuilder()
            .setCustomerId(customerId)
            .setCustomerName("Test Customer")
            .setCustomerCity("Test City")
            .setCustomerAddress("Test Address"))
        .addDetails(ActivityDetails.newBuilder()
            .setDescription("Test action")
            .setWho("Test User")
            .setWhen(Date.newBuilder().setYear(2024).setMonth(2).setDayOfTheMonth(29))
            .setHowFarInKms(100)
            .setHowLongInMins(120)))
        .build();
    assertThat(request.getValue()).isEqualTo(expected);
  }
}
