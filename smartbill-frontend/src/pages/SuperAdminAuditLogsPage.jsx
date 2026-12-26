
import { useEffect, useState } from "react";
import {
    Alert,
    Badge,
    Button,
    Card,
    Col,
    Form,
    Row,
    Spinner,
    Table
} from "react-bootstrap";

import {
    RefreshCw,
    Search,
    ShieldCheck
} from "lucide-react";

import superAdminAuditLogService from "../services/superAdminAuditLogService";
import "../styles/super-admin-audit-logs.css";

const PAGE_SIZE = 20;

const INITIAL_FILTERS = {
    businessId: "",
    action: "",
    entityType: "",
    fromDate: "",
    toDate: ""
};

function SuperAdminAuditLogsPage() {

    const [auditLogs, setAuditLogs] = useState([]);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const [page, setPage] = useState(0);
    const [totalPages, setTotalPages] = useState(0);
    const [totalElements, setTotalElements] = useState(0);

    const [filters, setFilters] = useState(INITIAL_FILTERS);
    const [appliedFilters, setAppliedFilters] = useState(INITIAL_FILTERS);

    const [reloadKey, setReloadKey] = useState(0);

    // Load audit logs whenever page or applied filters change.
    useEffect(() => {

        let active = true;

        const loadAuditLogs = async () => {

            try {
                setLoading(true);
                setError("");

                const requestFilters = {
                    ...appliedFilters,
                    page,
                    size: PAGE_SIZE,
                    fromDate: appliedFilters.fromDate
                        ? `${appliedFilters.fromDate}T00:00:00`
                        : "",
                    toDate: appliedFilters.toDate
                        ? `${appliedFilters.toDate}T23:59:59`
                        : ""
                };

                const data = await superAdminAuditLogService.getAuditLogs(
                    requestFilters
                );

                if (!active) return;

                setAuditLogs(data.content || []);
                setTotalPages(data.totalPages || 0);
                setTotalElements(data.totalElements || 0);

            } catch (err) {

                if (!active) return;

                setAuditLogs([]);
                setTotalPages(0);
                setTotalElements(0);

                setError(
                    err.response?.data?.message ||
                    "Unable to load audit logs. Please try again."
                );

            } finally {

                if (active) {
                    setLoading(false);
                }
            }
        };

        loadAuditLogs();

        return () => {
            active = false;
        };

    }, [page, appliedFilters, reloadKey]);

    // Update filter input values.
    const handleFilterChange = (event) => {

        const { name, value } = event.target;

        setFilters((previous) => ({
            ...previous,
            [name]: value
        }));
    };

    // Apply filters.
    const handleSearch = (event) => {

        event.preventDefault();

        if (
            filters.businessId &&
            (!Number.isInteger(Number(filters.businessId)) ||
                Number(filters.businessId) <= 0)
        ) {
            setError("Please enter a valid Business ID.");
            return;
        }

        if (
            filters.fromDate &&
            filters.toDate &&
            filters.toDate < filters.fromDate
        ) {
            setError("To date cannot be earlier than From date.");
            return;
        }

        setError("");
        setPage(0);

        setAppliedFilters({
            ...filters
        });

        setReloadKey((previous) => previous + 1);
    };

    // Reset all filters.
    const handleReset = () => {

        setFilters({ ...INITIAL_FILTERS });
        setAppliedFilters({ ...INITIAL_FILTERS });
        setPage(0);
        setError("");

        setReloadKey((previous) => previous + 1);
    };

    // Refresh current page and filters.
    const handleRefresh = () => {
        setReloadKey((previous) => previous + 1);
    };

    // Format date and time.
    const formatDate = (dateValue) => {

        if (!dateValue) return "-";

        const date = new Date(dateValue);

        if (Number.isNaN(date.getTime())) {
            return "-";
        }

        return date.toLocaleString("en-IN", {
            day: "2-digit",
            month: "short",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit"
        });
    };

    // Action badge colors.
    const getActionVariant = (action) => {

        const value = action?.toUpperCase();

        if (value === "CREATE") return "success";
        if (value === "UPDATE") return "primary";
        if (value === "DELETE") return "danger";
        if (value === "LOGIN") return "info";
        if (value === "LOGOUT") return "secondary";

        return "light";
    };

    return (

        <div className="super-admin-audit-page">

            {/* Page Header */}
            <div className="audit-page-header">

                <div>

                    <div className="audit-heading-icon">
                        <ShieldCheck size={22} />
                    </div>

                    <h2>Platform Audit Logs</h2>

                    <p>
                        Monitor recorded activities across all businesses.
                    </p>

                </div>

                <Button
                    variant="outline-secondary"
                    className="audit-refresh-btn"
                    onClick={handleRefresh}
                    disabled={loading}
                >
                    <RefreshCw size={16} />
                    Refresh
                </Button>

            </div>

            {/* Summary */}
            <Row className="mb-4">

                <Col md={6} xl={4}>

                    <Card className="audit-summary-card">

                        <Card.Body>

                            <span>Total Audit Records</span>

                            <h3>{totalElements}</h3>

                            <small>
                                Records matching current filters
                            </small>

                        </Card.Body>

                    </Card>

                </Col>

            </Row>

            {/* Filters */}
            <Card className="audit-filter-card">

                <Card.Body>

                    <h5>Filter Audit Records</h5>

                    <Form onSubmit={handleSearch}>

                        <Row className="g-3">

                            <Col md={4} lg={2}>

                                <Form.Label>
                                    Business ID
                                </Form.Label>

                                <Form.Control
                                    type="number"
                                    min="1"
                                    name="businessId"
                                    value={filters.businessId}
                                    onChange={handleFilterChange}
                                    placeholder="Business ID"
                                />

                            </Col>

                            <Col md={4} lg={2}>

                                <Form.Label>
                                    Action
                                </Form.Label>

                                <Form.Select
                                    name="action"
                                    value={filters.action}
                                    onChange={handleFilterChange}
                                >

                                    <option value="">
                                        All Actions
                                    </option>

                                    <option value="CREATE">
                                        CREATE
                                    </option>

                                    <option value="UPDATE">
                                        UPDATE
                                    </option>

                                    <option value="DELETE">
                                        DELETE
                                    </option>

                                    <option value="LOGIN">
                                        LOGIN
                                    </option>

                                    <option value="LOGOUT">
                                        LOGOUT
                                    </option>

                                </Form.Select>

                            </Col>

                            <Col md={4} lg={2}>

                                <Form.Label>
                                    Entity Type
                                </Form.Label>

                                <Form.Control
                                    type="text"
                                    name="entityType"
                                    value={filters.entityType}
                                    onChange={handleFilterChange}
                                    placeholder="e.g. PRODUCT"
                                />

                            </Col>

                            <Col md={6} lg={2}>

                                <Form.Label>
                                    From Date
                                </Form.Label>

                                <Form.Control
                                    type="date"
                                    name="fromDate"
                                    value={filters.fromDate}
                                    onChange={handleFilterChange}
                                />

                            </Col>

                            <Col md={6} lg={2}>

                                <Form.Label>
                                    To Date
                                </Form.Label>

                                <Form.Control
                                    type="date"
                                    name="toDate"
                                    value={filters.toDate}
                                    onChange={handleFilterChange}
                                />

                            </Col>

                            <Col
                                md={12}
                                lg={2}
                                className="audit-filter-actions"
                            >

                                <Button
                                    type="submit"
                                    className="audit-search-btn"
                                    disabled={loading}
                                >
                                    <Search size={16} />
                                    Search
                                </Button>

                                <Button
                                    type="button"
                                    variant="light"
                                    onClick={handleReset}
                                    disabled={loading}
                                >
                                    Reset
                                </Button>

                            </Col>

                        </Row>

                    </Form>

                </Card.Body>

            </Card>

            {/* Error */}
            {error && (

                <Alert
                    variant="danger"
                    className="mt-3"
                    dismissible
                    onClose={() => setError("")}
                >
                    {error}
                </Alert>

            )}

            {/* Audit Table */}
            <Card className="audit-table-card">

                <Card.Body>

                    <div className="audit-table-heading">

                        <div>

                            <h5>Activity History</h5>

                            <p>
                                Latest recorded platform activity
                            </p>

                        </div>

                        <span>
                            {totalElements} records
                        </span>

                    </div>

                    {loading ? (

                        <div className="audit-loading">

                            <Spinner animation="border" />

                            <p>
                                Loading audit logs...
                            </p>

                        </div>

                    ) : (

                        <div className="table-responsive">

                            <Table
                                hover
                                className="audit-table align-middle"
                            >

                                <thead>

                                    <tr>
                                        <th>ID</th>
                                        <th>Business</th>
                                        <th>User</th>
                                        <th>Action</th>
                                        <th>Entity</th>
                                        <th>Entity ID</th>
                                        <th>Description</th>
                                        <th>Date & Time</th>
                                    </tr>

                                </thead>

                                <tbody>

                                    {auditLogs.length > 0 ? (

                                        auditLogs.map((log) => {

                                            const badgeVariant =
                                                getActionVariant(log.action);

                                            return (

                                                <tr key={log.id}>

                                                    <td>
                                                        #{log.id}
                                                    </td>

                                                    <td>
                                                        {log.businessId ?? "-"}
                                                    </td>

                                                    <td>
                                                        {log.userId ?? "-"}
                                                    </td>

                                                    <td>

                                                        <Badge
                                                            bg={badgeVariant}
                                                            text={
                                                                badgeVariant === "light"
                                                                    ? "dark"
                                                                    : undefined
                                                            }
                                                        >
                                                            {log.action || "-"}
                                                        </Badge>

                                                    </td>

                                                    <td>
                                                        {log.entityType || "-"}
                                                    </td>

                                                    <td>
                                                        {log.entityId ?? "-"}
                                                    </td>

                                                    <td className="audit-description">
                                                        {log.description || "-"}
                                                    </td>

                                                    <td className="audit-date">
                                                        {formatDate(log.createdAt)}
                                                    </td>

                                                </tr>

                                            );

                                        })

                                    ) : (

                                        <tr>

                                            <td colSpan="8">

                                                <div className="audit-empty">
                                                    No audit records found.
                                                </div>

                                            </td>

                                        </tr>

                                    )}

                                </tbody>

                            </Table>

                        </div>

                    )}

                    {/* Pagination */}
                    <div className="audit-pagination">

                        <span>
                            Page {totalPages === 0 ? 0 : page + 1} of {totalPages}
                        </span>

                        <div>

                            <Button
                                variant="outline-secondary"
                                size="sm"
                                disabled={page === 0 || loading}
                                onClick={() => setPage((previous) => previous - 1)}
                            >
                                Previous
                            </Button>

                            <Button
                                variant="outline-secondary"
                                size="sm"
                                disabled={
                                    loading ||
                                    totalPages === 0 ||
                                    page >= totalPages - 1
                                }
                                onClick={() => setPage((previous) => previous + 1)}
                            >
                                Next
                            </Button>

                        </div>

                    </div>

                </Card.Body>

            </Card>

        </div>

    );

}

export default SuperAdminAuditLogsPage;
