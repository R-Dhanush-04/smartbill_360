
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import {
  FileText,
  TrendingUp,
  Receipt,
  FileSpreadsheet,
  BarChart3,
  ArrowRight,
} from "lucide-react";
import "../styles/reports.css";

const ReportsPage = () => {
  const navigate = useNavigate();

  const [selectedCategory, setSelectedCategory] = useState("all");

  const reports = [
    {
      id: "profit-loss",
      title: "Profit & Loss",
      description: "Review revenue, sales returns, costs and net profit.",
      category: "financial",
      icon: TrendingUp,
      color: "purple",
      path: "/profit-loss",
      action: "View Report",
    },
    {
      id: "gst",
      title: "GST Summary",
      description: "View taxable value, CGST, SGST, IGST and total GST.",
      category: "tax",
      icon: Receipt,
      color: "mint",
      path: "/reports/gst",
      action: "View GST Report",
    },
    {
      id: "gstr1",
      title: "GSTR-1 Report",
      description: "Review invoice-level GST information and export data.",
      category: "tax",
      icon: FileSpreadsheet,
      color: "peach",
      path: "/reports/gst",
      action: "View GSTR-1",
    },
    {
      id: "sales",
      title: "Sales Analytics",
      description: "Analyze daily, monthly and yearly sales performance.",
      category: "sales",
      icon: BarChart3,
      color: "blue",
      path: "/analytics",
      action: "View Analytics",
    },
  ];

  const filteredReports =
    selectedCategory === "all"
      ? reports
      : reports.filter(
          (report) => report.category === selectedCategory
        );

  return (
    <div className="reports-page">
      <div className="reports-header">
        <div>
          <h1>Reports Center</h1>
          <p>
            View financial performance, GST reports and business analytics.
          </p>
        </div>
      </div>

      <div className="reports-overview-card">
        <div className="reports-overview-icon">
          <FileText size={25} />
        </div>
        <div>
          <h2>Business Reports</h2>
          <p>
            All your important business reports are organized in one place.
            Select a report to view detailed information and available exports.
          </p>
        </div>
      </div>

      <div className="reports-filter-section">
        <div>
          <h3>Available Reports</h3>
          <p>Select a category to find your report.</p>
        </div>

        <div className="reports-filter-buttons">
          {[
            { value: "all", label: "All Reports" },
            { value: "financial", label: "Financial" },
            { value: "tax", label: "GST & Tax" },
            { value: "sales", label: "Sales" },
          ].map((filter) => (
            <button
              key={filter.value}
              className={
                selectedCategory === filter.value ? "active" : ""
              }
              onClick={() => setSelectedCategory(filter.value)}
            >
              {filter.label}
            </button>
          ))}
        </div>
      </div>

      <div className="reports-grid">
        {filteredReports.map((report) => {
          const Icon = report.icon;

          return (
            <div className="report-card" key={report.id}>
              <div className={`report-card-icon ${report.color}`}>
                <Icon size={23} />
              </div>

              <h3>{report.title}</h3>
              <p>{report.description}</p>

              <button
                className="report-open-button"
                onClick={() => navigate(report.path)}
              >
                {report.action}
                <ArrowRight size={16} />
              </button>
            </div>
          );
        })}
      </div>

      <div className="reports-export-info">
        <div className="reports-export-icon">
          <FileSpreadsheet size={22} />
        </div>
        <div>
          <h3>PDF & Excel Export</h3>
          <p>
            GST Summary and GSTR-1 reports support PDF and Excel downloads
            from the GST Reports page.
          </p>
        </div>
        <button onClick={() => navigate("/reports/gst")}>
          Open GST Reports
          <ArrowRight size={16} />
        </button>
      </div>
    </div>
  );
};

export default ReportsPage;
