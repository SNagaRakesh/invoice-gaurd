import './App.css';

function App() {
  return (
    <div className="app">
      <header className="header">
        <h2>SmartDocs</h2>
        <span>Invoice Processing</span>
      </header>

      <main className="main">
        <h1>Invoice Processing</h1>
        <p className='para'>Upload your invoice to extract and review its information.</p>

        <div className="upload-container">
          <div className="upload-icon">📄</div>
          <h3>Upload your invoice</h3>
          <p>Select a Pdf file to get started.</p>

          <input type="file" accept="application/pdf" id="file-upload"/>
        </div>
      </main>
    </div>
  );
}

export default App;