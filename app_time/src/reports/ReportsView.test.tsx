import React from "react";
import { act, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { ReportsView } from "./ReportsView";

jest.mock("../addressProvider", () => ({
  addressProvider: () => ({ host: "https://example.com" })
}));

const monthlyReportName = "Raport miesięczny - załączniki do faktur";

describe("ReportsView", () => {
  afterEach(() => {
    jest.restoreAllMocks();
  });

  it("renders one monthly report and preserves the high-contrast report links", () => {
    render(
      <ReportsView
        projectId="proj-1"
        idToken="token"
        from={{ year: 2026, month: 4, day: 1 }}
      />
    );

    expect(screen.getAllByRole("button", { name: /raport miesięczny/i })).toHaveLength(1);
    expect(screen.getByRole("button", { name: monthlyReportName })).toHaveClass("text-foreground");
    expect(screen.getByRole("button", { name: /zestawienie sumaryczne godzin/i })).toHaveClass("text-foreground");
    expect(screen.getByRole("button", { name: /lista klientów przypisanych do operatorów/i })).toHaveClass("text-foreground");
  });

  it("disables the monthly report when the start month is missing", async () => {
    const user = userEvent.setup();
    render(
      <ReportsView
        projectId="proj-1"
        idToken="token"
        from={{ year: 2026, month: 4, day: 1 }}
      />
    );

    const [, startMonth] = screen.getAllByRole("textbox");
    await user.clear(startMonth);

    expect(screen.getByRole("button", { name: monthlyReportName })).toBeDisabled();
  });

  it("requests the selected month's ZIP and opens its link after loading", async () => {
    const user = userEvent.setup();
    const openSpy = jest.spyOn(window, "open").mockImplementation(() => null);
    const downloadUrl = "https://example.com/report.zip";

    let resolveFetch: (value: Response) => void = () => undefined;
    const fetchPromise = new Promise<Response>((resolve) => {
      resolveFetch = resolve;
    });

    const fetchSpy = jest.spyOn(window, "fetch").mockReturnValue(fetchPromise);

    render(
      <ReportsView
        projectId="proj-1"
        idToken="token"
        from={{ year: 2026, month: 4, day: 1 }}
      />
    );

    const [, startMonth] = screen.getAllByRole("textbox");
    await user.clear(startMonth);
    await user.type(startMonth, "5");
    await user.click(screen.getByRole("button", { name: monthlyReportName }));

    expect(fetchSpy).toHaveBeenCalledTimes(1);
    expect(fetchSpy).toHaveBeenCalledWith("https://example.com/api/raporty/klienci-fun/proj-1/2026/5");
    expect(openSpy).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: /pobieranie raportu/i })).toBeDisabled();

    await act(async () => {
      resolveFetch({
        ok: true,
        json: async () => ({ url: downloadUrl, expires_at: "2026-06-01T00:00:00Z" })
      } as Response);
    });

    expect(openSpy).toHaveBeenCalledTimes(1);
    expect(openSpy).toHaveBeenCalledWith(downloadUrl, "_blank");
    expect(screen.getByRole("button", { name: monthlyReportName })).toBeEnabled();
  });

  it("reports a link failure without falling back to the legacy download", async () => {
    const user = userEvent.setup();
    const openSpy = jest.spyOn(window, "open").mockImplementation(() => null);
    const alertSpy = jest.spyOn(window, "alert").mockImplementation(() => undefined);
    jest.spyOn(console, "error").mockImplementation(() => undefined);
    const fetchSpy = jest.spyOn(window, "fetch").mockResolvedValue({ ok: false, status: 503 } as Response);

    render(
      <ReportsView
        projectId="proj-1"
        idToken="token"
        from={{ year: 2026, month: 4, day: 1 }}
      />
    );

    await user.click(screen.getByRole("button", { name: monthlyReportName }));

    await waitFor(() => expect(alertSpy).toHaveBeenCalledWith(
      "Failed to fetch report link: HTTP error! status: 503"
    ));

    expect(fetchSpy).toHaveBeenCalledTimes(1);
    expect(openSpy).not.toHaveBeenCalled();
    expect(screen.getByRole("button", { name: monthlyReportName })).toBeEnabled();
  });
});
