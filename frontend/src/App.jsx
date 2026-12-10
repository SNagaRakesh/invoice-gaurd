
import { useState } from 'react';
import './App.css';
import InvoiceReview from './InvoiceReview';

const API_BASE_URL = 'http://localhost:8080/api/invoices';

function App() {
  const [file, setFile] = useState(null);
  const [processing, setProcessing] = useState(false);
  const [invoice, setInvoice] = useState(null);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [fileInputKey, setFileInputKey] = useState(0);

  const handleUpload = async (e) => {
    e.preventDefault();

    if (!file) {
      setError('Please select a PDF file.');
      return;
    }

    setProcessing(true);
    setError('');
    setMessage('');
    setInvoice(null);

    try {
      const formData = new FormData();
      formData.append('file', file);

      // Upload PDF
      const uploadResponse = await fetch(
        `${API_BASE_URL}/upload`,
        {
          method: 'POST',
          body: formData
        }
      );

      const uploadData = await uploadResponse.json();

      if (!uploadResponse.ok) {
        throw new Error(
          uploadData.message || `Upload failed: ${uploadResponse.status}`
        );
      }

      // Retrieve extracted invoice details
      const reviewResponse = await fetch(
        `${API_BASE_URL}/${uploadData.id}`
      );

      const reviewData = await reviewResponse.json();

      if (!reviewResponse.ok) {
        throw new Error(
          reviewData.message || 'Unable to retrieve invoice details.'
        );
      }

      setInvoice(reviewData);

    } catch (err) {
      setError(err.message);
    } finally {
      setProcessing(false);
    }
  };

  const handleFinish = (successMessage) => {
    setInvoice(null);
    setFile(null);
    setMessage(successMessage);
    setFileInputKey(prev => prev + 1);
  };

  return (
    <div className="app">
      <header className="header">
        <h2>SmartDocs</h2>
        <span>Invoice Processing</span>
      </header>

      <main className="main">

        {!invoice && !processing && (
          <>
            <h1>Invoice Processing</h1>
            <p>
              Upload your invoice to extract and review its information.
            </p>

            {message && (
              <div className="success-message">
                {message}
              </div>
            )}

            {error && (
              <div className="error-message">
                {error}
              </div>
            )}

            <form onSubmit={handleUpload}>
              <div className="upload-container">
                <div className="upload-icon">📄</div>

                <h3>Upload your invoice</h3>

                <p>Select a PDF file to get started.</p>

                <input
                  key={fileInputKey}
                  type="file"
                  accept="application/pdf"
                  onChange={e => setFile(e.target.files[0] || null)}
                />

                <br />

                <button type="submit" disabled={!file}>
                  Upload Invoice
                </button>
              </div>
            </form>
          </>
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

        {invoice && (
          <InvoiceReview
            reviewData={invoice}
            onFinish={handleFinish}
          />
        )}

      </main>
    </div>
  );
}

export default App;
