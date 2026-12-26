import { useRef } from 'react';
import { Search, ScanBarcode, Camera } from 'lucide-react';

export default function ProductSearch({ search, onSearchChange, onSearch, onOpenScanner, loading, disabled }) {
  const inputRef = useRef(null);

  const handleSubmit = (event) => {
    event.preventDefault();
    const searchValue = search.trim();
    if (!searchValue || loading || disabled) return;
    onSearch(searchValue);
    inputRef.current?.focus();
  };

  return (
    <form className="pos-search" onSubmit={handleSubmit}>
      <div className="pos-search-icon">
        <ScanBarcode size={21} />
      </div>

      <input
        ref={inputRef}
        type="text"
        value={search}
        onChange={(event) => onSearchChange(event.target.value)}
        placeholder="Scan barcode or search product name / SKU..."
        autoComplete="off"
        disabled={disabled}
      />

      <button type="button" className="pos-scan-btn" onClick={onOpenScanner} disabled={disabled || loading} aria-label="Open camera scanner" title="Scan barcode with camera">
        <Camera size={18} />
        <span>Scan</span>
      </button>

      <button type="submit" disabled={loading || disabled || !search.trim()}>
        <Search size={18} />
        {loading ? 'Searching...' : 'Search'}
      </button>
    </form>
  );
}
