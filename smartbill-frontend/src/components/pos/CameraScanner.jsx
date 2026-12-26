import { useEffect, useRef, useState } from 'react';
import { Camera, CameraOff, RefreshCw, SwitchCamera, X, AlertCircle } from 'lucide-react';

const SCAN_COOLDOWN_MS = 1800;

const getDetector = () => {
  if (typeof window === 'undefined' || !('BarcodeDetector' in window)) return null;
  try {
    return new window.BarcodeDetector({ formats: ['ean_13', 'ean_8', 'code_128', 'code_39', 'upc_a', 'upc_e', 'qr_code', 'itf'] });
  } catch {
    try { return new window.BarcodeDetector(); } catch { return null; }
  }
};

const stopStream = (stream) => {
  if (!stream) return;
  stream.getTracks().forEach((track) => track.stop());
};

const CameraScanner = ({ open, onClose, onDetected }) => {
  const videoRef = useRef(null);
  const streamRef = useRef(null);
  const rafRef = useRef(null);
  const timerRef = useRef(null);
  const lastScanRef = useRef({ value: '', at: 0 });
  const [status, setStatus] = useState('idle');
  const [error, setError] = useState('');
  const [facingMode, setFacingMode] = useState('environment');
  const [devices, setDevices] = useState([]);
  const [deviceId, setDeviceId] = useState('');
  const detectorRef = useRef(getDetector());

  const cleanup = () => {
    if (rafRef.current) { cancelAnimationFrame(rafRef.current); rafRef.current = null; }
    if (timerRef.current) { window.clearTimeout(timerRef.current); timerRef.current = null; }
    stopStream(streamRef.current);
    streamRef.current = null;
    if (videoRef.current) { videoRef.current.srcObject = null; }
  };

  const listCameras = async () => {
    if (!navigator.mediaDevices?.enumerateDevices) return;
    try {
      const all = await navigator.mediaDevices.enumerateDevices();
      const cams = all.filter((d) => d.kind === 'videoinput');
      setDevices(cams);
      if (!deviceId && cams[0]?.deviceId) setDeviceId(cams[0].deviceId);
    } catch {
      // ignore device list errors; camera can still work
    }
  };

  const startCamera = async (mode = facingMode, preferredDeviceId = deviceId) => {
    setError('');
    setStatus('starting');
    cleanup();

    if (!navigator.mediaDevices?.getUserMedia) {
      setStatus('error');
      setError('Camera access is not available in this browser. Use manual barcode entry.');
      return;
    }
    if (!detectorRef.current) {
      setStatus('error');
      setError('Barcode scanning is not supported by this browser. Use manual barcode entry or try Chrome/Edge.');
      return;
    }

    const constraints = preferredDeviceId
      ? { video: { deviceId: { exact: preferredDeviceId }, width: { ideal: 1280 }, height: { ideal: 720 } }, audio: false }
      : { video: { facingMode: { ideal: mode }, width: { ideal: 1280 }, height: { ideal: 720 } }, audio: false };

    try {
      const stream = await navigator.mediaDevices.getUserMedia(constraints);
      streamRef.current = stream;
      const video = videoRef.current;
      if (!video) { stopStream(stream); return; }
      video.srcObject = stream;
      await video.play();
      await listCameras();
      setStatus('scanning');
      scanLoop();
    } catch (err) {
      cleanup();
      setStatus('error');
      const name = err?.name || '';
      if (name === 'NotAllowedError' || name === 'PermissionDeniedError') {
        setError('Camera permission was denied. Allow camera access in your browser settings, or use manual barcode entry.');
      } else if (name === 'NotFoundError' || name === 'DevicesNotFoundError') {
        setError('No camera device was found. Connect a camera or use manual barcode entry.');
      } else if (name === 'NotReadableError' || name === 'TrackStartError') {
        setError('The camera is currently in use by another app. Close it and try again.');
      } else {
        setError('Unable to start the camera. Check permissions and try again.');
      }
    }
  };

  const scanLoop = async () => {
    const video = videoRef.current;
    const detector = detectorRef.current;
    if (!video || !detector || !streamRef.current) return;

    const tick = async () => {
      if (!streamRef.current || !videoRef.current) return;
      try {
        if (video.readyState >= 2) {
          const barcodes = await detector.detect(video);
          const value = barcodes?.[0]?.rawValue?.trim();
          if (value) {
            const now = Date.now();
            const last = lastScanRef.current;
            if (!(last.value === value && now - last.at < SCAN_COOLDOWN_MS)) {
              lastScanRef.current = { value, at: now };
              onDetected(value);
            }
          }
        }
      } catch {
        // detection frame errors are non-fatal; continue scanning
      }
      if (streamRef.current) timerRef.current = window.setTimeout(tick, 220);
    };

    tick();
  };

  useEffect(() => {
    if (!open) return undefined;
    const id = window.setTimeout(() => { startCamera(facingMode, deviceId); }, 0);
    return () => { window.clearTimeout(id); cleanup(); setStatus('idle'); setError(''); };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open]);

  useEffect(() => () => cleanup(), []);

  if (!open) return null;

  const handleClose = () => { cleanup(); setStatus('idle'); setError(''); onClose(); };
  const handleRestart = () => startCamera(facingMode, deviceId);
  const handleSwitchFacing = async () => {
    const next = facingMode === 'environment' ? 'user' : 'environment';
    setFacingMode(next);
    setDeviceId('');
    await startCamera(next, '');
  };
  const handleDeviceChange = async (e) => {
    const nextId = e.target.value;
    setDeviceId(nextId);
    await startCamera(facingMode, nextId);
  };

  return (
    <div className="pos-scan-backdrop" role="dialog" aria-modal="true" aria-label="Camera barcode scanner" onClick={handleClose}>
      <div className="pos-scan-modal" onClick={(e) => e.stopPropagation()}>
        <div className="pos-scan-header">
          <div>
            <span className="pos-eyebrow">BARCODE SCANNER</span>
            <h3>Scan product barcode</h3>
            <p>Point the camera at a barcode. Detection runs automatically.</p>
          </div>
          <button type="button" className="pos-scan-close" onClick={handleClose} aria-label="Close scanner"><X size={20} /></button>
        </div>

        <div className="pos-scan-preview">
          <video ref={videoRef} className="pos-scan-video" autoPlay playsInline muted />
          <div className="pos-scan-frame" aria-hidden="true"><span /></div>
          {status !== 'scanning' && (
            <div className="pos-scan-overlay">
              {status === 'starting' && <><RefreshCw size={22} className="sb-spin" /><span>Starting camera...</span></>}
              {status === 'error' && <><CameraOff size={24} /><span>Scanner unavailable</span></>}
              {status === 'idle' && <><Camera size={24} /><span>Camera is off</span></>}
            </div>
          )}
        </div>

        <div className="pos-scan-status">
          <span className={`pos-scan-dot ${status === 'scanning' ? 'live' : ''}`} />
          <span>{status === 'scanning' ? 'Scanning live — hold barcode steady inside the frame.' : status === 'starting' ? 'Requesting camera access...' : 'Camera not active.'}</span>
        </div>

        {error && <div className="pos-scan-error"><AlertCircle size={17} /><span>{error}</span></div>}

        <div className="pos-scan-controls">
          {devices.length > 1 && (
            <label className="pos-scan-device">
              <span>Camera</span>
              <select value={deviceId} onChange={handleDeviceChange}>
                {devices.map((d, i) => <option key={d.deviceId || i} value={d.deviceId}>{d.label || `Camera ${i + 1}`}</option>)}
              </select>
            </label>
          )}
          <div className="pos-scan-actions">
            <button type="button" className="sr-outline-button" onClick={handleSwitchFacing}><SwitchCamera size={16} />Switch camera</button>
            <button type="button" className="sr-outline-button" onClick={handleRestart}><RefreshCw size={16} />Restart</button>
            <button type="button" className="sr-primary-button" onClick={handleClose}>Done</button>
          </div>
        </div>

        <p className="pos-scan-note">Tip: you can also type or paste a barcode in the search box. Duplicate scans are ignored briefly.</p>
      </div>
    </div>
  );
};

export default CameraScanner;
