
import { useCallback, useEffect, useState } from "react";
import { Modal, Button, Form, Table, Row, Col, Card, Spinner, Alert, Badge } from "react-bootstrap";
import { Search, RefreshCw, CreditCard, CheckCircle, Clock, XCircle } from "lucide-react";
import superAdminPaymentService from "../services/superAdminPaymentService";
import "../styles/super-admin-payments.css";

const initialSummary = {
    totalPayments: 0,
    pendingPayments: 0,
    successfulPayments: 0,
    failedPayments: 0,
    cancelledPayments: 0,
    successfulRevenue: 0
};

const formatCurrency = (amount, currency = "INR") =>
    new Intl.NumberFormat("en-IN", {
        style: "currency",
        currency: currency || "INR"
    }).format(Number(amount || 0));

const formatDate = (value) =>
    value ? new Date(value).toLocaleString("en-IN") : "-";

const getStatusVariant = (status) => {
    switch (status) {
        case "SUCCESS": return "success";
        case "PENDING": return "warning";
        case "FAILED": return "danger";
        case "CANCELLED": return "secondary";
        default: return "light";
    }
};

function SuperAdminPaymentsPage() {
    const [payments, setPayments] = useState([]);
    const [summary, setSummary] = useState(initialSummary);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [selectedPayment, setSelectedPayment] = useState(null);
    const [showDetails, setShowDetails] = useState(false);

    const [search, setSearch] = useState("");
    const [status, setStatus] = useState("");
    const [fromDate, setFromDate] = useState("");
    const [toDate, setToDate] = useState("");

    const [page, setPage] = useState(0);
    const [totalPages, setTotalPages] = useState(0);
    const [totalElements, setTotalElements] = useState(0);

    const loadPayments = useCallback(async () => {
        try {
            setLoading(true);
            setError("");

            const params = {
                page,
                size: 10,
                sort: "createdAt,desc"
            };

            if (search.trim()) params.search = search.trim();
            if (status) params.status = status;
            if (fromDate) params.fromDate = `${fromDate}T00:00:00`;
            if (toDate) params.toDate = `${toDate}T23:59:59`;

            const data = await superAdminPaymentService.getAllPayments(params);

            setPayments(data.content || []);
            setTotalPages(data.totalPages || 0);
            setTotalElements(data.totalElements || 0);
        } catch (err) {
            setError(err.response?.data?.message || "Unable to load payments.");
        } finally {
            setLoading(false);
        }
    }, [page, search, status, fromDate, toDate]);

    const loadSummary = useCallback(async () => {
        try {
            const data = await superAdminPaymentService.getPaymentSummary();
            setSummary({ ...initialSummary, ...data });
        } catch (err) {
            setError(err.response?.data?.message || "Unable to load payment summary.");
        }
    }, []);

    useEffect(() => {
        let active = true;

        const fetchPayments = async () => {
            try {
                setLoading(true);
                setError("");

                const params = {
                    page,
                    size: 10,
                    sort: "createdAt,desc"
                };

                if (search.trim()) params.search = search.trim();
                if (status) params.status = status;
                if (fromDate) params.fromDate = `${fromDate}T00:00:00`;
                if (toDate) params.toDate = `${toDate}T23:59:59`;

                const data = await superAdminPaymentService.getAllPayments(params);

                if (!active) return;

                setPayments(data.content || []);
                setTotalPages(data.totalPages || 0);
                setTotalElements(data.totalElements || 0);
            } catch (err) {
                if (active) {
                    setError(err.response?.data?.message || "Unable to load payments.");
                }
            } finally {
                if (active) {
                    setLoading(false);
                }
            }
        };

        fetchPayments();

        return () => {
            active = false;
        };
    }, [page, search, status, fromDate, toDate]);

    useEffect(() => {
        let active = true;

        const fetchSummary = async () => {
            try {
                const data = await superAdminPaymentService.getPaymentSummary();

                if (active) {
                    setSummary({ ...initialSummary, ...data });
                }
            } catch (err) {
                if (active) {
                    setError(err.response?.data?.message || "Unable to load payment summary.");
                }
            }
        };

        fetchSummary();

        return () => {
            active = false;
        };
    }, []);

    const handleSearch = (event) => {
        event.preventDefault();
        setPage(0);
        loadPayments();
    };

    const handleReset = () => {
        setSearch("");
        setStatus("");
        setFromDate("");
        setToDate("");
        setPage(0);
    };

    const openDetails = (payment) => {
        setSelectedPayment(payment);
        setShowDetails(true);
    };

    const summaryCards = [
        {
            title: "Total Payments",
            value: summary.totalPayments,
            icon: CreditCard,
            color: "purple"
        },
        {
            title: "Successful",
            value: summary.successfulPayments,
            icon: CheckCircle,
            color: "green"
        },
        {
            title: "Pending",
            value: summary.pendingPayments,
            icon: Clock,
            color: "yellow"
        },
        {
            title: "Failed",
            value: summary.failedPayments,
            icon: XCircle,
            color: "red"
        }
    ];

    return (
        <div className="super-admin-payments">
            <div className="payments-header">
                <div>
                    <h2>Payments Management</h2>
                    <p>Monitor subscription payments across all businesses.</p>
                </div>
                <Button className="payments-refresh" onClick={() => {
                    loadPayments();
                    loadSummary();
                }}>
                    <RefreshCw size={16} /> Refresh
                </Button>
            </div>

            <Row className="g-3 mb-4">
                {summaryCards.map((item) => {
                    const Icon = item.icon;
                    return (
                        <Col xl={3} sm={6} key={item.title}>
                            <Card className="payment-summary-card">
                                <Card.Body>
                                    <div className={`payment-summary-icon ${item.color}`}>
                                        <Icon size={21} />
                                    </div>
                                    <p>{item.title}</p>
                                    <h3>{item.value}</h3>
                                </Card.Body>
                            </Card>
                        </Col>
                    );
                })}
            </Row>

            <Card className="payment-revenue-card mb-4">
                <Card.Body>
                    <span>Successful Subscription Revenue</span>
                    <h2>{formatCurrency(summary.successfulRevenue)}</h2>
                    <small>Based on successful subscription payments</small>
                </Card.Body>
            </Card>

            <Card className="payment-filter-card mb-4">
                <Card.Body>
                    <Form onSubmit={handleSearch}>
                        <Row className="g-3 align-items-end">
                            <Col lg={3} md={6}>
                                <Form.Label>Search</Form.Label>
                                <div className="payment-search-box">
                                    <Search size={17} />
                                    <Form.Control
                                        value={search}
                                        onChange={(e) => setSearch(e.target.value)}
                                        placeholder="Business, plan or payment ID"
                                    />
                                </div>
                            </Col>

                            <Col lg={2} md={6}>
                                <Form.Label>Payment Status</Form.Label>
                                <Form.Select
                                    value={status}
                                    onChange={(e) => {
                                        setStatus(e.target.value);
                                        setPage(0);
                                    }}
                                >
                                    <option value="">All Statuses</option>
                                    <option value="SUCCESS">Success</option>
                                    <option value="PENDING">Pending</option>
                                    <option value="FAILED">Failed</option>
                                    <option value="CANCELLED">Cancelled</option>
                                </Form.Select>
                            </Col>

                            <Col lg={2} md={6}>
                                <Form.Label>From Date</Form.Label>
                                <Form.Control
                                    type="date"
                                    value={fromDate}
                                    onChange={(e) => {
                                        setFromDate(e.target.value);
                                        setPage(0);
                                    }}
                                />
                            </Col>

                            <Col lg={2} md={6}>
                                <Form.Label>To Date</Form.Label>
                                <Form.Control
                                    type="date"
                                    value={toDate}
                                    onChange={(e) => {
                                        setToDate(e.target.value);
                                        setPage(0);
                                    }}
                                />
                            </Col>

                            <Col lg={3}>
                                <div className="payment-filter-actions">
                                    <Button type="submit">Search</Button>
                                    <Button type="button" variant="outline-secondary" onClick={handleReset}>
                                        Reset
                                    </Button>
                                </div>
                            </Col>
                        </Row>
                    </Form>
                </Card.Body>
            </Card>

            {error && <Alert variant="danger">{error}</Alert>}

            <Card className="payment-table-card">
                <Card.Body>
                    <div className="payment-table-heading">
                        <div>
                            <h5>Subscription Payment Records</h5>
                            <span>{totalElements} records found</span>
                        </div>
                    </div>

                    {loading ? (
                        <div className="payment-loading">
                            <Spinner animation="border" />
                            <p>Loading payments...</p>
                        </div>
                    ) : payments.length === 0 ? (
                        <div className="payment-empty">
                            <CreditCard size={35} />
                            <h5>No payments found</h5>
                            <p>Try changing your search or filters.</p>
                        </div>
                    ) : (
                        <>
                            <div className="table-responsive">
                                <Table hover className="payment-table align-middle">
                                    <thead>
                                        <tr>
                                            <th>Payment ID</th>
                                            <th>Business</th>
                                            <th>Plan</th>
                                            <th>Amount</th>
                                            <th>Status</th>
                                            <th>Payment Date</th>
                                            <th>Action</th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {payments.map((payment) => (
                                            <tr key={payment.id}>
                                                <td>
                                                    <strong>#{payment.id}</strong>
                                                    <small>{payment.providerPaymentId}</small>
                                                </td>
                                                <td>{payment.businessName}</td>
                                                <td>{payment.planName}</td>
                                                <td>
                                                    <strong>{formatCurrency(payment.amount, payment.currency)}</strong>
                                                </td>
                                                <td>
                                                    <Badge bg={getStatusVariant(payment.paymentStatus)}>
                                                        {payment.paymentStatus}
                                                    </Badge>
                                                </td>
                                                <td>{formatDate(payment.createdAt)}</td>
                                                <td>
                                                    <Button
                                                        size="sm"
                                                        variant="outline-primary"
                                                        onClick={() => openDetails(payment)}
                                                    >
                                                        View
                                                    </Button>
                                                </td>
                                            </tr>
                                        ))}
                                    </tbody>
                                </Table>
                            </div>

                            <div className="payment-pagination">
                                <span>Page {page + 1} of {Math.max(totalPages, 1)}</span>
                                <div>
                                    <Button
                                        size="sm"
                                        variant="outline-secondary"
                                        disabled={page === 0}
                                        onClick={() => setPage((prev) => prev - 1)}
                                    >
                                        Previous
                                    </Button>
                                    <Button
                                        size="sm"
                                        variant="outline-secondary"
                                        disabled={page + 1 >= totalPages}
                                        onClick={() => setPage((prev) => prev + 1)}
                                    >
                                        Next
                                    </Button>
                                </div>
                            </div>
                        </>
                    )}
                </Card.Body>
            </Card>

            <Modal show={showDetails} onHide={() => setShowDetails(false)} centered>
                <Modal.Header closeButton>
                    <Modal.Title>Payment Details</Modal.Title>
                </Modal.Header>
                <Modal.Body>
                    {selectedPayment && (
                        <div className="payment-detail-list">
                            <p><span>Payment ID</span><strong>#{selectedPayment.id}</strong></p>
                            <p><span>Provider Payment ID</span><strong>{selectedPayment.providerPaymentId}</strong></p>
                            <p><span>Business</span><strong>{selectedPayment.businessName}</strong></p>
                            <p><span>Business ID</span><strong>{selectedPayment.businessId}</strong></p>
                            <p><span>Subscription ID</span><strong>{selectedPayment.subscriptionId}</strong></p>
                            <p><span>Plan</span><strong>{selectedPayment.planName}</strong></p>
                            <p><span>Amount</span><strong>{formatCurrency(selectedPayment.amount, selectedPayment.currency)}</strong></p>
                            <p><span>Payment Type</span><strong>{selectedPayment.paymentType || "-"}</strong></p>
                            <p><span>Status</span><Badge bg={getStatusVariant(selectedPayment.paymentStatus)}>{selectedPayment.paymentStatus}</Badge></p>
                            <p><span>Created At</span><strong>{formatDate(selectedPayment.createdAt)}</strong></p>
                            <p><span>Paid At</span><strong>{formatDate(selectedPayment.paidAt)}</strong></p>
                            <p><span>Failure Reason</span><strong>{selectedPayment.failureReason || "-"}</strong></p>
                        </div>
                    )}
                </Modal.Body>
                <Modal.Footer>
                    <Button variant="secondary" onClick={() => setShowDetails(false)}>Close</Button>
                </Modal.Footer>
            </Modal>
        </div>
    );
}

export default SuperAdminPaymentsPage;
