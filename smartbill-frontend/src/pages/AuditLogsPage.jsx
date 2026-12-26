import { useEffect, useState } from "react";
import { Alert, Badge, Button, Spinner, Table } from "react-bootstrap";
import { RefreshCw, ShieldCheck } from "lucide-react";
import auditLogService from "../services/auditLogService";
import "../styles/super-admin-audit-logs.css";

function AuditLogsPage() {
  const [auditLogs, setAuditLogs] = useState([]);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [refreshKey, setRefreshKey] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;

    const fetchAuditLogs = async () => {
      setLoading(true);
      setError("");

      try {
        const response = await auditLogService.getAll(page, 20);

        if (!active) return;

        setAuditLogs(Array.isArray(response?.content) ? response.content : []);
        setTotalPages(response?.totalPages || 0);
        setTotalElements(response?.totalElements || 0);
      } catch (err) {
        if (!active) return;

        setAuditLogs([]);
        setTotalPages(0);
        setTotalElements(0);
        setError(
          err.response?.data?.message ||
            err.response?.data?.detail ||
            "Unable to load business audit logs."
        );
      } finally {
        if (active) {
          setLoading(false);
        }
      }
    };

    fetchAuditLogs();

    return () => {
      active = false;
    };
  }, [page, refreshKey]);

  const formatDate = (value) => {
    if (!value) return "-";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) return "-";

    return date.toLocaleString("en-IN", {
      day: "2-digit",
      month: "short",
      year: "numeric",
      hour: "2-digit",
      minute: "2-digit",
    });
  };

  const getActionVariant = (action) => {
    const value = String(action || "").toUpperCase();

    if (value === "CREATE") return "success";
    if (value === "UPDATE") return "primary";
    if (value === "DELETE") return "danger";
    if (value === "LOGIN") return "info";
    if (value === "LOGOUT") return "secondary";

    return "light";
  };

  return (
    <div className="super-admin-audit-page">
      <div className="audit-page-header">
        <div>
          <div className="audit-heading-icon">
            <ShieldCheck size={22} />
          </div>
          <h2>Business Audit Logs</h2>
          <p>Review activity recorded within your business workspace.</p>
        </div>

        <Button
          variant="outline-secondary"
          className="audit-refresh-btn"
          onClick={() => setRefreshKey((current) => current + 1)}
          disabled={loading}
        >
          <RefreshCw size={16} />
          Refresh
        </Button>
      </div>

      <div className="row mb-4">
        <div className="col-md-6 col-xl-4">
          <div className="card audit-summary-card">
            <div className="card-body">
              <span>Total Audit Records</span>
              <h3>{totalElements}</h3>
              <small>Activity records for the selected business</small>
            </div>
          </div>
        </div>
      </div>

      {error && (
        <Alert variant="danger" dismissible onClose={() => setError("")}>
          {error}
        </Alert>
      )}

      <div className="card audit-table-card">
        <div className="card-body">
          <div className="audit-table-heading">
            <div>
              <h5>Activity History</h5>
              <p>Latest recorded business activity</p>
            </div>
            <span>{totalElements} records</span>
          </div>

          {loading ? (
            <div className="audit-loading">
              <Spinner animation="border" />
              <p>Loading audit logs...</p>
            </div>
          ) : (
            <div className="table-responsive">
              <Table hover className="audit-table align-middle">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>User</th>
                    <th>Action</th>
                    <th>Entity</th>
                    <th>Entity ID</th>
                    <th>Description</th>
                    <th>Date &amp; Time</th>
                  </tr>
                </thead>

                <tbody>
                  {auditLogs.length > 0 ? (
                    auditLogs.map((log) => {
                      const variant = getActionVariant(log.action);

                      return (
                        <tr key={log.id}>
                          <td>#{log.id}</td>
                          <td>{log.userId ?? "-"}</td>
                          <td>
                            <Badge
                              bg={variant}
                              text={variant === "light" ? "dark" : undefined}
                            >
                              {log.action || "UNKNOWN"}
                            </Badge>
                          </td>
                          <td>{log.entityType || "-"}</td>
                          <td>{log.entityId ?? "-"}</td>
                          <td className="audit-description">
                            {log.description || "-"}
                          </td>
                          <td className="audit-date">{formatDate(log.createdAt)}</td>
                        </tr>
                      );
                    })
                  ) : (
                    <tr>
                      <td colSpan="7" className="text-center py-5">
                        No business audit records found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </Table>
            </div>
          )}

          <div className="audit-pagination">
            <span>
              Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
            </span>

            <div>
              <Button
                variant="outline-secondary"
                disabled={loading || page <= 0}
                onClick={() => setPage((current) => Math.max(0, current - 1))}
              >
                Previous
              </Button>
              <Button
                variant="outline-secondary"
                disabled={loading || page + 1 >= totalPages}
                onClick={() => setPage((current) => current + 1)}
              >
                Next
              </Button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

export default AuditLogsPage;
