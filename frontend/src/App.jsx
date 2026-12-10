
import { useState } from 'react';
import './App.css';

const API_BASE_URL = 'http://localhost:8080/api/invoices';

function App() {
  const [file, setFile] = useState(null);
  const [processing, setProcessing] = useState(false);
  const [invoice, setInvoice] = useState(null);
  const [error, setError] = useState('');

  const handleUpload = async (e) => {
    e.preventDefault();

    if (!file) {
      setError('Please select a PDF file.');
      return;
    }

    setProcessing(true);
    setError('');
    setInvoice(null);

    try {
      const formData = new FormData();
      formData.append('file', file);

      // Upload PDF and wait for backend processing
      const uploadResponse = await fetch(
        `${API_BASE_URL}/upload`,
        {
          method: 'POST',
          body: formData
        }
      );

      if (!uploadResponse.ok) {
        throw new Error('Invoice processing failed. Please try again.');
      }

      const uploadData = await uploadResponse.json();

      // Fetch extracted invoice details
      const reviewResponse = await fetch(
        `${API_BASE_URL}/${uploadData.id}`
      );

      if (!reviewResponse.ok) {
        throw new Error('Unable to retrieve invoice details.');
      }

      const reviewData = await reviewResponse.json();

      setInvoice(reviewData);

    } catch (err) {
      setError(err.message);
    } finally {
      setProcessing(false);
    }
  };

  return (
    <div className="app">
      <header className="header">
        <h2>SmartDocs</h2>
        <span>Invoice Processing</span>
      </header>

      <main className="main">
        <h1>Invoice Processing</h1>
        <p>Upload your invoice to extract and review its information.</p>

        {!processing && !invoice && (
          <form onSubmit={handleUpload}>
            <div className="upload-container">
              <div className="upload-icon">📄</div>
              <h3>Upload your invoice</h3>
              <p>Select a PDF file to get started.</p>

              <input
                type="file"
                accept="application/pdf"
                onChange={(e) => setFile(e.target.files[0])}
              />

              <br />

              <button type="submit" disabled={!file}>
                Upload Invoice
              </button>
            </div>
          </form>
        )}

        {processing && (
          <div className="processing-container">
            <div className="loader"></div>
            <h2>AI is processing your invoice</h2>
            <p>
              Extracting invoice information and analyzing
              the document. This may take a few moments.
            </p>
          </div>
        )}

        {error && (
          <div className="error-message">
            {error}
          </div>
        )}

        {invoice && (
          <div className="review-container">
            <h2>Extracted Invoice Details</h2>

            <p><strong>Vendor:</strong> {invoice.invoice.vendorName}</p>
            <p><strong>Invoice Number:</strong> {invoice.invoice.invoiceNumber}</p>
            <p><strong>Invoice Date:</strong> {invoice.invoice.invoiceDate}</p>
            <p><strong>Due Date:</strong> {invoice.invoice.dueDate}</p>
            <p><strong>Subtotal:</strong> {invoice.invoice.subtotal}</p>
            <p><strong>Tax:</strong> {invoice.invoice.taxAmount}</p>
            <p><strong>Total:</strong> {invoice.invoice.totalAmount}</p>

            <h3>Line Items</h3>

            {invoice.invoice.lineItems?.map((item, index) => (
              <div key={index}>
                <p>
                  {item.description} - {item.amount}
                </p>
              </div>
            ))}
          </div>
        )}

      </main>
    </div>
  );
}

export default App;
