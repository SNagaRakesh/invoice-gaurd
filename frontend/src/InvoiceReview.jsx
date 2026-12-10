
import { useState } from 'react';

const API_BASE_URL = 'http://localhost:8080/api/invoices';

function InvoiceReview({ reviewData, onFinish }) {
  const [invoice, setInvoice] = useState(() => ({
    ...reviewData.invoice,
    lineItems: reviewData.invoice.lineItems.map(item => ({ ...item }))
  }));

  const [processing, setProcessing] = useState(false);
  const [error, setError] = useState('');

  const updateField = (field, value) => {
    setInvoice(prev => ({
      ...prev,
      [field]: value
    }));
  };

  const updateLineItem = (index, field, value) => {
    setInvoice(prev => ({
      ...prev,
      lineItems: prev.lineItems.map((item, i) =>
        i === index ? { ...item, [field]: value } : item
      )
    }));
  };

  const handleApprove = async () => {
    setProcessing(true);
    setError('');

    try {
      const response = await fetch(
        `${API_BASE_URL}/${reviewData.id}/approve`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json'
          },
          body: JSON.stringify({ invoice })
        }
      );

      const data = await response.json();

      if (!response.ok) {
        throw new Error(data.message || 'Unable to approve invoice.');
      }

      onFinish(data.message);
    } catch (err) {
      setError(err.message);
    } finally {
      setProcessing(false);
    }
  };

  const handleReject = async () => {
    setProcessing(true);
    setError('');

    try {
      const response = await fetch(
        `${API_BASE_URL}/${reviewData.id}/reject`,
        { method: 'POST' }
      );

      const data = await response.json();

      if (!response.ok) {
        throw new Error(data.message || 'Unable to reject invoice.');
      }

      onFinish(data.message);
    } catch (err) {
      setError(err.message);
    } finally {
      setProcessing(false);
    }
  };

  const renderInput = (label, field, type = 'text') => (
    <label className="field">
      <span>{label}</span>
      <input
        type={type}
        value={invoice[field] ?? ''}
        onChange={e => updateField(field, e.target.value)}
      />
    </label>
  );

  return (
    <main className="review-page">
      <h1>Review Invoice</h1>
      <p>Verify and edit the extracted invoice information.</p>

      {error && <div className="error-message">{error}</div>}

      <section className="review-section">
        <h2>Invoice Details</h2>

        <div className="form-grid">
          {renderInput('Vendor Name', 'vendorName')}
          {renderInput('Invoice Number', 'invoiceNumber')}
          {renderInput('Invoice Date', 'invoiceDate', 'date')}
          {renderInput('Due Date', 'dueDate', 'date')}
          {renderInput('Currency', 'currency')}
          {renderInput('Subtotal', 'subtotal', 'number')}
          {renderInput('Tax Amount', 'taxAmount', 'number')}
          {renderInput('Total Amount', 'totalAmount', 'number')}
        </div>
      </section>

      <section className="review-section">
        <h2>Line Items</h2>

        {invoice.lineItems?.map((item, index) => (
          <div className="line-item" key={index}>
            <h3>Item {index + 1}</h3>

            {Object.entries(item).map(([field, value]) => (
              <label className="field" key={field}>
                <span>{field}</span>
                <input
                  type={typeof value === 'number' ? 'number' : 'text'}
                  value={value ?? ''}
                  onChange={e =>
                    updateLineItem(
                      index,
                      field,
                      typeof value === 'number'
                        ? Number(e.target.value)
                        : e.target.value
                    )
                  }
                />
              </label>
            ))}
          </div>
        ))}
      </section>

      <div className="review-actions">
        <button
          className="approve-button"
          onClick={handleApprove}
          disabled={processing}
        >
          {processing ? 'Processing...' : 'Approve Invoice'}
        </button>

        <button
          className="reject-button"
          onClick={handleReject}
          disabled={processing}
        >
          {processing ? 'Processing...' : 'Reject Invoice'}
        </button>
      </div>
    </main>
  );
}

export default InvoiceReview;
