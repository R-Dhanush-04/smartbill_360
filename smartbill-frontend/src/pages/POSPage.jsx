
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { CheckCircle2, RefreshCw } from 'lucide-react';

import ProductSearch from '../components/pos/ProductSearch';
import ProductGrid from '../components/pos/ProductGrid';
import CartPanel from '../components/pos/CartPanel';
import BillSummary from '../components/pos/BillSummary';
import PaymentModal from '../components/pos/PaymentModal';
import CameraScanner from '../components/pos/CameraScanner';

import {
  getBranches,
  searchPosProducts,
  createInvoice,
  createPayment,
  getPaymentSummary,
} from '../services/posService';

import '../styles/pos.css';

function getErrorMessage(error) {
  return (
    error?.response?.data?.message ||
    error?.response?.data?.detail ||
    error?.message ||
    'Something went wrong. Please try again.'
  );
}

export default function POSPage() {
  const [branches, setBranches] = useState([]);
  const [branchId, setBranchId] = useState('');
  const [placeOfSupplyStateCode, setPlaceOfSupplyStateCode] = useState('');

  const [products, setProducts] = useState([]);
  const [cart, setCart] = useState([]);
  const [searchValue, setSearchValue] = useState('');
  const [scannerOpen, setScannerOpen] = useState(false);

  const [searchLoading, setSearchLoading] = useState(false);
  const [pageLoading, setPageLoading] = useState(true);
  const [invoiceLoading, setInvoiceLoading] = useState(false);
  const [paymentLoading, setPaymentLoading] = useState(false);

  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [invoice, setInvoice] = useState(null);
  const [paymentOpen, setPaymentOpen] = useState(false);

  const searchRequestRef = useRef(0);
  const branchIdRef = useRef('');
  const isMountedRef = useRef(false);

  useEffect(() => {
    isMountedRef.current = true;

    return () => {
      isMountedRef.current = false;
    };
  }, []);

  const loadProducts = useCallback(async (search = '', targetBranchId = branchIdRef.current) => {
    if (!targetBranchId) {
      setError('Please select a branch first.');
      return;
    }

    const requestId = ++searchRequestRef.current;
    const requestedBranchId = targetBranchId;

    try {
      setSearchLoading(true);
      setError('');

      const data = await searchPosProducts(requestedBranchId, search);

      if (
        isMountedRef.current &&
        requestId === searchRequestRef.current &&
        requestedBranchId === branchIdRef.current
      ) {
        setProducts(Array.isArray(data) ? data : []);
      }
    } catch (err) {
      if (isMountedRef.current && requestId === searchRequestRef.current) {
        setProducts([]);
        setError(getErrorMessage(err));
      }
    } finally {
      if (isMountedRef.current && requestId === searchRequestRef.current) {
        setSearchLoading(false);
      }
    }
  }, []);

  useEffect(() => {
    let active = true;

    const fetchBranches = async () => {
      try {
        setPageLoading(true);
        setError('');

        const data = await getBranches();
        const activeBranches = Array.isArray(data)
          ? data.filter((branch) => branch?.active)
          : [];

        if (!active) return;

        setBranches(activeBranches);

        if (activeBranches.length === 1) {
          const initialBranchId = String(activeBranches[0].id);
          branchIdRef.current = initialBranchId;
          setBranchId(initialBranchId);
          await loadProducts('', initialBranchId);
        }
      } catch (err) {
        if (active) {
          setError(getErrorMessage(err));
        }
      } finally {
        if (active) {
          setPageLoading(false);
        }
      }
    };

    fetchBranches();

    return () => {
      active = false;
    };
  }, [loadProducts]);

  const handleBranchChange = (event) => {
    const nextBranchId = event.target.value;

    searchRequestRef.current++;
    branchIdRef.current = nextBranchId;
    setBranchId(nextBranchId);
    setCart([]);
    setProducts([]);
    setSearchValue('');
    setError('');
    setSuccess('');

    if (nextBranchId) {
      loadProducts('', nextBranchId);
    }
  };

  const handleSearch = (value) => {
    const next = (value ?? searchValue).trim();
    setSearchValue(next);
    loadProducts(next);
  };

  const handleBarcodeDetected = (code) => {
    const value = String(code || '').trim();
    if (!value || !branchIdRef.current) return;
    setSearchValue(value);
    loadProducts(value);
  };

  const addToCart = (product) => {
    setError('');
    setSuccess('');

    const availableQuantity = Number(product.availableQuantity);
    const price = Number(product.price);

    if (!Number.isFinite(availableQuantity) || availableQuantity <= 0) {
      setError('This product is out of stock.');
      return;
    }

    if (!Number.isFinite(price) || price < 0) {
      setError('Invalid product price.');
      return;
    }

    setCart((currentCart) => {
      const existing = currentCart.find(
        (item) => item.productId === product.productId
      );

      if (existing) {
        if (existing.quantity >= availableQuantity) {
          setError('Available stock limit reached.');
          return currentCart;
        }

        return currentCart.map((item) =>
          item.productId === product.productId
            ? { ...item, quantity: item.quantity + 1 }
            : item
        );
      }

      return [
        ...currentCart,
        {
          productId: product.productId,
          productName: product.productName,
          price,
          availableQuantity,
          quantity: 1,
          discountAmount: 0,
        },
      ];
    });
  };

  const updateQuantity = (productId, quantity) => {
    if (!Number.isInteger(quantity)) return;

    if (quantity <= 0) {
      setCart((items) =>
        items.filter((item) => item.productId !== productId)
      );
      return;
    }

    setCart((items) =>
      items.map((item) => {
        if (item.productId !== productId) return item;

        if (quantity > item.availableQuantity) {
          setError('Quantity cannot exceed available stock.');
          return item;
        }

        return { ...item, quantity };
      })
    );
  };

  const updateDiscount = (productId, value) => {
    const discount = Number(value);

    if (!Number.isFinite(discount) || discount < 0) return;

    setCart((items) =>
      items.map((item) => {
        if (item.productId !== productId) return item;

        const maximum = item.price * item.quantity;

        return {
          ...item,
          discountAmount: Math.min(discount, maximum),
        };
      })
    );
  };

  const removeFromCart = (productId) => {
    setCart((items) =>
      items.filter((item) => item.productId !== productId)
    );
  };

  const subtotal = useMemo(
    () => cart.reduce((total, item) => total + item.price * item.quantity, 0),
    [cart]
  );

  const totalDiscount = useMemo(
    () => cart.reduce((total, item) => total + item.discountAmount, 0),
    [cart]
  );

  const totalQuantity = useMemo(
    () => cart.reduce((total, item) => total + item.quantity, 0),
    [cart]
  );

  const handleCreateInvoice = async () => {
    if (invoice) {
      setPaymentOpen(true);
      return;
    }

    if (invoiceLoading || paymentLoading) return;

    if (!branchId) {
      setError('Please select a branch.');
      return;
    }

    if (!/^[0-9]{2}$/.test(placeOfSupplyStateCode)) {
      setError('Enter a valid 2-digit place of supply state code.');
      return;
    }

    if (!cart.length) {
      setError('Please add at least one product.');
      return;
    }

    try {
      setInvoiceLoading(true);
      setError('');
      setSuccess('');

      const invoiceRequest = {
        branchId: Number(branchId),
        customerId: null,
        placeOfSupplyStateCode,
        items: cart.map((item) => ({
          productId: item.productId,
          quantity: item.quantity,
          reservationId: null,
          discountAmount: Number(item.discountAmount).toFixed(2),
        })),
      };

      const createdInvoice = await createInvoice(invoiceRequest);

      if (!createdInvoice?.id) {
        throw new Error(
          'Invoice response did not contain an invoice ID. Verify invoice status before retrying.'
        );
      }

      setInvoice(createdInvoice);
      setPaymentOpen(true);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setInvoiceLoading(false);
    }
  };

  const handlePayment = async (paymentRequest) => {
    if (paymentLoading || !invoice) return;

    try {
      setPaymentLoading(true);
      setError('');

      await createPayment(paymentRequest);

      let summary = null;

      try {
        summary = await getPaymentSummary(paymentRequest.invoiceId);
      } catch {
        // Payment API succeeded. Summary refresh can be retried separately.
      }

      setPaymentOpen(false);
      setSuccess(
        summary
          ? `Payment recorded for invoice ${invoice.invoiceNumber}.`
          : `Payment submitted for invoice ${invoice.invoiceNumber}.`
      );

      setInvoice(null);
      setCart([]);
      await loadProducts('');
    } catch (err) {
      setError(
        `Payment status could not be confirmed for invoice ${invoice.invoiceNumber}. Check its payment summary before retrying. ${getErrorMessage(err)}`
      );
    } finally {
      setPaymentLoading(false);
    }
  };

  const startNewSale = () => {
    if (invoiceLoading || paymentLoading || invoice) return;

    setCart([]);
    setSearchValue('');
    setError('');
    setSuccess('');
    loadProducts('');
  };

  if (pageLoading) {
    return <div className="pos-page-loading">Loading POS...</div>;
  }

  return (
    <main className="pos-page">
      <header className="pos-header">
        <div>
          <span className="pos-eyebrow">SMARTBILL 360</span>
          <h1>Point of Sale</h1>
          <p>Fast, simple and frictionless billing.</p>
        </div>

        <button
          type="button"
          className="pos-refresh-btn"
          onClick={() => loadProducts('')}
          disabled={!branchId || searchLoading || Boolean(invoice)}
        >
          <RefreshCw size={17} />
          Refresh
        </button>
      </header>

      {error && (
        <div className="pos-alert pos-alert-error" role="alert">
          {error}
        </div>
      )}

      {success && (
        <div className="pos-alert pos-alert-success" role="status">
          <CheckCircle2 size={19} />
          {success}
          <button type="button" onClick={startNewSale}>
            New Sale
          </button>
        </div>
      )}

      <section className="pos-toolbar">
        <div className="pos-field">
          <label htmlFor="posBranch">Select branch</label>
          <select
            id="posBranch"
            value={branchId}
            disabled={Boolean(invoice) || invoiceLoading || paymentLoading}
            onChange={handleBranchChange}
          >
            <option value="">Choose a branch</option>
            {branches.map((branch) => (
              <option key={branch.id} value={branch.id}>
                {branch.name} ({branch.branchCode})
              </option>
            ))}
          </select>
        </div>

        <div className="pos-field">
          <label htmlFor="posStateCode">Place of supply state code</label>
          <input
            id="posStateCode"
            type="text"
            inputMode="numeric"
            maxLength={2}
            placeholder="e.g. 33"
            value={placeOfSupplyStateCode}
            disabled={Boolean(invoice) || invoiceLoading || paymentLoading}
            onChange={(event) =>
              setPlaceOfSupplyStateCode(
                event.target.value.replace(/\D/g, '').slice(0, 2)
              )
            }
          />
        </div>
      </section>

      <div className="pos-layout">
        <section className="pos-products-section">
          <div className="pos-section-heading">
            <div>
              <h2>Products</h2>
              <p>Scan barcode or find a product.</p>
            </div>
            <span>{products.length} results</span>
          </div>

          <ProductSearch
            search={searchValue}
            onSearchChange={setSearchValue}
            onSearch={handleSearch}
            onOpenScanner={() => setScannerOpen(true)}
            loading={searchLoading}
            disabled={!branchId || Boolean(invoice)}
          />

          <ProductGrid
            products={products}
            onAdd={addToCart}
            loading={searchLoading}
          />
        </section>

        <aside className="pos-checkout-section">
          <CartPanel
            items={cart}
            onQuantityChange={updateQuantity}
            onDiscountChange={updateDiscount}
            onRemove={removeFromCart}
          />

          <BillSummary
            subtotal={subtotal}
            discount={totalDiscount}
            itemCount={totalQuantity}
            onCheckout={handleCreateInvoice}
            loading={invoiceLoading || paymentLoading}
          />
        </aside>
      </div>

      {paymentOpen && invoice && (
        <PaymentModal
          invoice={invoice}
          onClose={() => {
            if (!paymentLoading) setPaymentOpen(false);
          }}
          onPay={handlePayment}
          loading={paymentLoading}
        />
      )}

      {invoice && !paymentOpen && (
        <div className="pos-alert pos-alert-error">
          Invoice {invoice.invoiceNumber} is awaiting payment.
          <button type="button" onClick={() => setPaymentOpen(true)}>
            Continue Payment
          </button>
        </div>
      )}

      <CameraScanner
        open={scannerOpen}
        onClose={() => setScannerOpen(false)}
        onDetected={handleBarcodeDetected}
      />
    </main>
  );
}
