
import api from "../api/axios";

const reportExportService = {
  downloadGstSummaryPdf: (startDate, endDate, branchId) =>
    api.get("/api/reports/export/gst-summary/pdf", {
      params: {
        startDate,
        endDate,
        ...(branchId ? { branchId } : {}),
      },
      responseType: "blob",
    }),

  downloadGstSummaryExcel: (startDate, endDate, branchId) =>
    api.get("/api/reports/export/gst-summary/excel", {
      params: {
        startDate,
        endDate,
        ...(branchId ? { branchId } : {}),
      },
      responseType: "blob",
    }),

  downloadGstr1Pdf: (startDate, endDate, branchId) =>
    api.get("/api/reports/export/gstr1/pdf", {
      params: {
        startDate,
        endDate,
        ...(branchId ? { branchId } : {}),
      },
      responseType: "blob",
    }),

  downloadGstr1Excel: (startDate, endDate, branchId) =>
    api.get("/api/reports/export/gstr1/excel", {
      params: {
        startDate,
        endDate,
        ...(branchId ? { branchId } : {}),
      },
      responseType: "blob",
    }),
};

export default reportExportService;
