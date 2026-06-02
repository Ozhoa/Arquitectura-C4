import { useState, useCallback } from "react";

const API_BASE = "http://localhost:8080/api/verificador";

// ── Mock API for demo (remove in prod) ───────────────────────
const MOCK_MODE = true;

async function apiCall(endpoint) {
  if (!MOCK_MODE) {
    const res = await fetch(API_BASE + endpoint);
    return res.json();
  }
  // Simulate network delay
  await new Promise(r => setTimeout(r, 800 + Math.random() * 600));
  return mockResponse(endpoint);
}

function mockResponse(endpoint) {
  if (endpoint.includes("/contribuyente/existe")) {
    const ruc = new URLSearchParams(endpoint.split("?")[1]).get("ruc");
    if (!ruc || !ruc.match(/^\d{13}$/) || !ruc.endsWith("001")) {
      return { success: false, message: "El RUC no corresponde a una persona natural válida.", errorCode: "RUC_FORMATO_INVALIDO" };
    }
    return { success: true, data: { existe: true, ruc, esPersonaNatural: true }, message: "RUC válido y registrado en el SRI" };
  }
  if (endpoint.includes("/contribuyente/datos")) {
    const ruc = new URLSearchParams(endpoint.split("?")[1]).get("ruc");
    const nombres = ["ANA SOFÍA GARCÍA TORRES", "CARLOS ANDRÉS PÉREZ MOLINA", "MARÍA ELENA LÓPEZ VEGA"];
    return {
      success: true,
      data: {
        numeroRuc: ruc,
        razonSocial: nombres[parseInt(ruc[2]) % 3],
        nombreComercial: nombres[parseInt(ruc[2]) % 3].split(" ").slice(0,2).join(" "),
        estadoContribuyente: "ACTIVO",
        tipoContribuyente: "NATURAL",
        tipoPersona: "NATURAL",
        esPersonaNatural: true,
        actividadesEconomicas: [{ descripcion: "ACTIVIDADES DE CONSULTORIA" }]
      }
    };
  }
  if (endpoint.includes("/vehiculo")) {
    const placa = new URLSearchParams(endpoint.split("?")[1]).get("placa");
    const vehiculos = [
      { marca: "TOYOTA", modelo: "COROLLA", anio: "2021", color: "BLANCO PERLA", clase: "AUTOMÓVIL", tipo: "SEDÁN", cilindraje: "1800CC", combustible: "GASOLINA", nroPasajeros: 5 },
      { marca: "CHEVROLET", modelo: "D-MAX", anio: "2019", color: "NEGRO METÁLICO", clase: "CAMIONETA", tipo: "DOBLE CABINA", cilindraje: "2400CC", combustible: "DIÉSEL", nroPasajeros: 5 },
      { marca: "HYUNDAI", modelo: "TUCSON", anio: "2022", color: "GRIS PLATA", clase: "AUTOMÓVIL", tipo: "SUV", cilindraje: "2000CC", combustible: "GASOLINA", nroPasajeros: 5 },
    ];
    const v = vehiculos[placa.charCodeAt(0) % 3];
    return { success: true, data: { ...v, numeroPlaca: placa.toUpperCase() } };
  }
  if (endpoint.includes("/licencia")) {
    const params = new URLSearchParams(endpoint.split("?")[1]);
    const cedula = params.get("cedula");
    const tieneInfracciones = parseInt(cedula[2]) % 2 === 0;
    return {
      success: true,
      message: "Datos obtenidos directamente de la ANT",
      data: {
        cedula,
        puntosMaximos: 30,
        puntosActuales: tieneInfracciones ? 25 : 30,
        estadoLicencia: "VIGENTE",
        fuenteDatos: "ANT_LIVE",
        datosDesdeCache: false,
        fechaConsulta: new Date().toISOString(),
        infracciones: tieneInfracciones ? [
          { fecha: "2024-03-15", descripcion: "EXCESO DE VELOCIDAD (>40KM/H SOBRE LÍMITE)", puntosDescontados: 3, estado: "PAGADA", lugar: "AV. SHYRIS Y PORTUGAL", numeroResolucion: "ANT-2024-001234" },
          { fecha: "2024-07-22", descripcion: "NO RESPETAR SEÑAL DE TRÁNSITO", puntosDescontados: 2, estado: "NOTIFICADA", lugar: "CALLE 10 DE AGOSTO", numeroResolucion: "ANT-2024-005678" }
        ] : []
      }
    };
  }
  return { success: false, message: "Endpoint no encontrado", errorCode: "NOT_FOUND" };
}

// ── Icon components ───────────────────────────────────────────
const Icon = ({ d, size = 20, color = "currentColor", strokeWidth = 1.5 }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none"
    stroke={color} strokeWidth={strokeWidth} strokeLinecap="round" strokeLinejoin="round">
    <path d={d} />
  </svg>
);

const CheckIcon = ({ size }) => <Icon size={size} d="M20 6L9 17l-5-5" />;
const AlertIcon = ({ size }) => <Icon size={size} d="M12 9v4m0 4h.01M10.29 3.86L1.82 18a2 2 0 001.71 3h16.94a2 2 0 001.71-3L13.71 3.86a2 2 0 00-3.42 0z" />;
const CarIcon = ({ size }) => <Icon size={size} d="M5 17H3a2 2 0 01-2-2V5a2 2 0 012-2h11l5 9-5 9H3a2 2 0 01-2-2zM14 5v14" />;
const IdIcon = ({ size }) => <Icon size={size} d="M10 9h4M10 13h4M4 6h16a1 1 0 011 1v10a1 1 0 01-1 1H4a1 1 0 01-1-1V7a1 1 0 011-1z" />;
const ShieldIcon = ({ size }) => <Icon size={size} d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z" />;
const DatabaseIcon = ({ size }) => <Icon size={size} d="M12 2a9 3 0 019 3v14a9 3 0 01-18 0V5a9 3 0 019-3zM3 12a9 3 0 0018 0M3 8a9 3 0 0018 0" />;
const MailIcon = ({ size }) => <Icon size={size} d="M4 4h16c1.1 0 2 .9 2 2v12c0 1.1-.9 2-2 2H4c-1.1 0-2-.9-2-2V6c0-1.1.9-2 2-2zm16 2l-8 5-8-5" />;

// ── Step indicator ────────────────────────────────────────────
function StepDot({ num, label, state }) {
  const colors = {
    done:    { bg: "#10b981", border: "#10b981", text: "#fff", labelCol: "#10b981" },
    active:  { bg: "#0ea5e9", border: "#0ea5e9", text: "#fff", labelCol: "#0f172a" },
    pending: { bg: "#f8fafc", border: "#cbd5e1", text: "#94a3b8", labelCol: "#94a3b8" },
    error:   { bg: "#ef4444", border: "#ef4444", text: "#fff", labelCol: "#ef4444" },
  };
  const c = colors[state] || colors.pending;
  return (
    <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 6 }}>
      <div style={{
        width: 36, height: 36, borderRadius: "50%",
        background: c.bg, border: `2px solid ${c.border}`,
        display: "flex", alignItems: "center", justifyContent: "center",
        color: c.text, fontWeight: 700, fontSize: 14,
        fontFamily: "'DM Mono', monospace",
        transition: "all 0.3s ease",
        boxShadow: state === "active" ? "0 0 0 4px #0ea5e920" : "none"
      }}>
        {state === "done" ? <CheckIcon size={16} /> : num}
      </div>
      <span style={{ fontSize: 11, color: c.labelCol, fontWeight: 500, textAlign: "center", maxWidth: 72, lineHeight: 1.3 }}>
        {label}
      </span>
    </div>
  );
}

function StepLine({ done }) {
  return (
    <div style={{ flex: 1, height: 2, background: done ? "#10b981" : "#e2e8f0",
      marginTop: -18, transition: "background 0.5s ease" }} />
  );
}

// ── Info card ─────────────────────────────────────────────────
function InfoCard({ label, value, accent }) {
  if (!value) return null;
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 3 }}>
      <span style={{ fontSize: 11, color: "#94a3b8", fontWeight: 500, textTransform: "uppercase", letterSpacing: "0.05em" }}>
        {label}
      </span>
      <span style={{ fontSize: 14, color: accent || "#0f172a", fontWeight: 600 }}>
        {value}
      </span>
    </div>
  );
}

// ── Data section card ─────────────────────────────────────────
function DataSection({ icon, title, children, accentColor = "#0ea5e9", badge }) {
  return (
    <div style={{
      background: "#fff", borderRadius: 16, border: "1px solid #e2e8f0",
      overflow: "hidden", boxShadow: "0 1px 3px rgba(0,0,0,0.06)"
    }}>
      <div style={{
        padding: "16px 20px", borderBottom: "1px solid #f1f5f9",
        display: "flex", alignItems: "center", gap: 10,
        background: `linear-gradient(135deg, ${accentColor}08, ${accentColor}04)`
      }}>
        <div style={{ color: accentColor }}>{icon}</div>
        <span style={{ fontWeight: 700, color: "#0f172a", fontSize: 15 }}>{title}</span>
        {badge && (
          <span style={{
            marginLeft: "auto", padding: "3px 10px", borderRadius: 20,
            fontSize: 11, fontWeight: 700,
            background: badge.color + "15", color: badge.color
          }}>{badge.text}</span>
        )}
      </div>
      <div style={{ padding: "16px 20px" }}>{children}</div>
    </div>
  );
}

// ── Points bar ────────────────────────────────────────────────
function PointsBar({ actual, maximo }) {
  const pct = (actual / maximo) * 100;
  const color = pct > 66 ? "#10b981" : pct > 33 ? "#f59e0b" : "#ef4444";
  return (
    <div>
      <div style={{ display: "flex", justifyContent: "space-between", marginBottom: 8 }}>
        <span style={{ fontSize: 13, color: "#64748b" }}>Puntos vigentes</span>
        <span style={{ fontSize: 20, fontWeight: 800, color, fontFamily: "'DM Mono', monospace" }}>
          {actual} <span style={{ fontSize: 13, color: "#94a3b8", fontWeight: 400 }}>/ {maximo}</span>
        </span>
      </div>
      <div style={{ height: 10, background: "#f1f5f9", borderRadius: 5, overflow: "hidden" }}>
        <div style={{
          width: `${pct}%`, height: "100%", borderRadius: 5,
          background: `linear-gradient(90deg, ${color}, ${color}cc)`,
          transition: "width 1s ease"
        }} />
      </div>
    </div>
  );
}

// ── Infraction row ────────────────────────────────────────────
function InfractionRow({ inf }) {
  const estadoColor = inf.estado === "PAGADA" ? "#10b981" : "#f59e0b";
  return (
    <div style={{
      padding: "12px 14px", borderRadius: 10, background: "#fafafa",
      border: "1px solid #f1f5f9", marginBottom: 8
    }}>
      <div style={{ display: "flex", justifyContent: "space-between", marginBottom: 4 }}>
        <span style={{ fontSize: 12, fontWeight: 700, color: "#0f172a", maxWidth: "70%" }}>
          {inf.descripcion}
        </span>
        <span style={{
          fontSize: 11, fontWeight: 700, padding: "2px 8px", borderRadius: 6,
          background: estadoColor + "15", color: estadoColor
        }}>{inf.estado}</span>
      </div>
      <div style={{ display: "flex", gap: 16, flexWrap: "wrap" }}>
        {[
          ["📅", inf.fecha],
          ["📍", inf.lugar],
          ["−" + inf.puntosDescontados + " pts", null, "#ef4444"],
        ].map(([label, val, color], i) => (
          <span key={i} style={{ fontSize: 11, color: color || "#64748b", fontFamily: "'DM Mono', monospace" }}>
            {label}{val ? " " + val : ""}
          </span>
        ))}
      </div>
    </div>
  );
}

// ── Input field ───────────────────────────────────────────────
function Field({ label, value, onChange, placeholder, hint, error, disabled, maxLength, pattern, type = "text" }) {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 6 }}>
      <label style={{ fontSize: 13, fontWeight: 600, color: "#374151" }}>{label}</label>
      <input
        type={type}
        value={value}
        onChange={e => onChange(e.target.value)}
        placeholder={placeholder}
        disabled={disabled}
        maxLength={maxLength}
        style={{
          padding: "11px 14px", borderRadius: 10, fontSize: 15,
          fontFamily: "'DM Mono', monospace", fontWeight: 500,
          border: error ? "1.5px solid #ef4444" : "1.5px solid #e2e8f0",
          background: disabled ? "#f8fafc" : "#fff",
          color: "#0f172a", outline: "none",
          transition: "border-color 0.2s",
          letterSpacing: "0.05em"
        }}
        onFocus={e => { if (!disabled && !error) e.target.style.borderColor = "#0ea5e9"; }}
        onBlur={e => { if (!error) e.target.style.borderColor = "#e2e8f0"; }}
      />
      {hint && !error && <span style={{ fontSize: 11, color: "#94a3b8" }}>{hint}</span>}
      {error && <span style={{ fontSize: 11, color: "#ef4444" }}>{error}</span>}
    </div>
  );
}

// ── Loading spinner ───────────────────────────────────────────
function Spinner() {
  return (
    <div style={{ display: "inline-block", width: 18, height: 18,
      border: "2.5px solid #ffffff40", borderTopColor: "#fff",
      borderRadius: "50%", animation: "spin 0.7s linear infinite" }} />
  );
}

// ── Cache badge ───────────────────────────────────────────────
function CacheBadge({ source }) {
  const conf = {
    "REDIS_CACHE":  { text: "⚡ Redis Cache", bg: "#8b5cf6", icon: "⚡" },
    "FALLBACK":     { text: "🔄 Cache Fallback", bg: "#f59e0b", icon: "🔄" },
    "ANT_LIVE":     { text: "🟢 ANT en vivo", bg: "#10b981", icon: "🟢" },
    "ERROR":        { text: "❌ Sin datos", bg: "#ef4444", icon: "❌" },
  };
  const c = conf[source] || conf["ANT_LIVE"];
  return (
    <span style={{
      padding: "3px 10px", borderRadius: 20, fontSize: 11, fontWeight: 700,
      background: c.bg + "15", color: c.bg
    }}>{c.text}</span>
  );
}

// ── MAIN APP ──────────────────────────────────────────────────
export default function App() {
  const [email, setEmail]         = useState("");
  const [ruc, setRuc]             = useState("");
  const [placa, setPlaca]         = useState("");
  const [step, setStep]           = useState(0);
  const [loading, setLoading]     = useState(false);
  const [error, setError]         = useState("");
  const [contribuyente, setContribuyente] = useState(null);
  const [vehiculo, setVehiculo]   = useState(null);
  const [licencia, setLicencia]   = useState(null);
  const [fieldErrors, setFieldErrors] = useState({});

  const clearError = () => { setError(""); setFieldErrors({}); };

  // ── Paso 1: verificar RUC ─────────────────────────────────
  const handleVerificarRuc = useCallback(async () => {
    clearError();
    const errs = {};
    if (!email.match(/^[^\s@]+@[^\s@]+\.[^\s@]+$/))
      errs.email = "Ingrese un correo electrónico válido";
    if (!ruc.match(/^\d{13}$/))
      errs.ruc = "El RUC debe tener exactamente 13 dígitos numéricos";
    if (Object.keys(errs).length) { setFieldErrors(errs); return; }

    setLoading(true);
    try {
      const res = await apiCall(`/contribuyente/existe?ruc=${ruc}`);
      if (!res.success) { setError(res.message); setLoading(false); return; }

      const datos = await apiCall(`/contribuyente/datos?ruc=${ruc}`);
      if (!datos.success) { setError(datos.message); setLoading(false); return; }

      setContribuyente(datos.data);
      setStep(1);
    } catch (e) {
      setError("No se pudo conectar con el servidor. Verifique su conexión.");
    }
    setLoading(false);
  }, [email, ruc]);

  // ── Paso 2: obtener vehículo ──────────────────────────────
  const handleConsultarVehiculo = useCallback(async () => {
    clearError();
    if (!placa.match(/^[A-Za-z]{3}\d{3,4}$|^[A-Za-z0-9]{6,8}$/)) {
      setFieldErrors({ placa: "Formato de placa inválido (ej: ABC1234)" });
      return;
    }
    setLoading(true);
    try {
      const res = await apiCall(`/vehiculo?placa=${placa.toUpperCase()}`);
      if (!res.success) { setError(res.message); setLoading(false); return; }
      setVehiculo(res.data);
      setStep(2);
    } catch (e) {
      setError("Error consultando el vehículo.");
    }
    setLoading(false);
  }, [placa]);

  // ── Paso 3: consultar licencia ANT ────────────────────────
  const handleConsultarLicencia = useCallback(async () => {
    clearError();
    setLoading(true);
    try {
      const cedula = ruc.substring(0, 10);
      const res = await apiCall(`/licencia?cedula=${cedula}&placa=${placa.toUpperCase()}`);
      setLicencia(res.data);
      setStep(3);
    } catch (e) {
      setError("Error consultando la ANT. Usando datos en caché si están disponibles.");
    }
    setLoading(false);
  }, [ruc, placa]);

  const handleReset = () => {
    setStep(0); setEmail(""); setRuc(""); setPlaca("");
    setContribuyente(null); setVehiculo(null); setLicencia(null);
    setError(""); setFieldErrors({});
  };

  const stepState = (n) => {
    if (step > n) return "done";
    if (step === n) return "active";
    return "pending";
  };

  return (
    <div style={{ minHeight: "100vh", background: "linear-gradient(135deg, #f0f9ff 0%, #e0f2fe 50%, #f0fdf4 100%)", fontFamily: "'Inter', system-ui, sans-serif" }}>
      <style>{`
        @import url('https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&family=DM+Mono:wght@400;500&display=swap');
        @keyframes spin { to { transform: rotate(360deg); } }
        @keyframes fadeIn { from { opacity:0; transform:translateY(12px); } to { opacity:1; transform:translateY(0); } }
        * { box-sizing: border-box; margin: 0; padding: 0; }
      `}</style>

      {/* Header */}
      <div style={{
        background: "linear-gradient(135deg, #0c1a2e, #1a3a5c)",
        padding: "0 24px",
        boxShadow: "0 4px 24px rgba(0,0,0,0.15)"
      }}>
        <div style={{ maxWidth: 720, margin: "0 auto", padding: "20px 0", display: "flex", alignItems: "center", gap: 14 }}>
          <div style={{
            width: 44, height: 44, borderRadius: 12,
            background: "linear-gradient(135deg, #0ea5e9, #6366f1)",
            display: "flex", alignItems: "center", justifyContent: "center"
          }}>
            <ShieldIcon size={22} color="#fff" />
          </div>
          <div>
            <div style={{ color: "#fff", fontWeight: 800, fontSize: 18, letterSpacing: "-0.02em" }}>
              Verificador SRI · ANT
            </div>
            <div style={{ color: "#94a3b8", fontSize: 12 }}>
              Consulta de contribuyentes y licencias de conducir
            </div>
          </div>
          <div style={{ marginLeft: "auto", display: "flex", gap: 8 }}>
            <span style={{ padding: "4px 10px", borderRadius: 6, background: "#10b98120", color: "#10b981", fontSize: 11, fontWeight: 600 }}>SRI</span>
            <span style={{ padding: "4px 10px", borderRadius: 6, background: "#8b5cf620", color: "#a78bfa", fontSize: 11, fontWeight: 600 }}>ANT</span>
            <span style={{ padding: "4px 10px", borderRadius: 6, background: "#f59e0b20", color: "#fbbf24", fontSize: 11, fontWeight: 600 }}>REDIS</span>
          </div>
        </div>
      </div>

      <div style={{ maxWidth: 720, margin: "0 auto", padding: "32px 16px 64px" }}>

        {/* Step indicator */}
        <div style={{
          background: "#fff", borderRadius: 16, padding: "20px 32px",
          marginBottom: 24, border: "1px solid #e2e8f0",
          boxShadow: "0 1px 3px rgba(0,0,0,0.06)"
        }}>
          <div style={{ display: "flex", alignItems: "center" }}>
            <StepDot num={1} label="Verificar RUC" state={stepState(0)} />
            <StepLine done={step >= 1} />
            <StepDot num={2} label="Datos Vehículo" state={stepState(1)} />
            <StepLine done={step >= 2} />
            <StepDot num={3} label="Licencia ANT" state={stepState(2)} />
            <StepLine done={step >= 3} />
            <StepDot num={4} label="Resultado" state={stepState(3)} />
          </div>
        </div>

        {/* Error banner */}
        {error && (
          <div style={{
            background: "#fef2f2", border: "1px solid #fecaca", borderRadius: 12,
            padding: "12px 16px", marginBottom: 20, display: "flex", gap: 10, alignItems: "flex-start",
            animation: "fadeIn 0.3s ease"
          }}>
            <AlertIcon size={18} color="#ef4444" />
            <div>
              <div style={{ fontWeight: 600, color: "#dc2626", fontSize: 13 }}>Error en la consulta</div>
              <div style={{ color: "#7f1d1d", fontSize: 13, marginTop: 2 }}>{error}</div>
            </div>
            <button onClick={clearError} style={{ marginLeft: "auto", background: "none", border: "none", cursor: "pointer", color: "#ef4444", fontSize: 18 }}>×</button>
          </div>
        )}

        {/* PASO 0: Formulario inicial */}
        {step === 0 && (
          <div style={{ background: "#fff", borderRadius: 16, border: "1px solid #e2e8f0", overflow: "hidden", boxShadow: "0 1px 3px rgba(0,0,0,0.06)", animation: "fadeIn 0.4s ease" }}>
            <div style={{
              padding: "20px 24px", borderBottom: "1px solid #f1f5f9",
              background: "linear-gradient(135deg, #0ea5e908, #6366f108)"
            }}>
              <div style={{ fontWeight: 800, color: "#0f172a", fontSize: 17, marginBottom: 4 }}>
                Verificación de Contribuyente
              </div>
              <div style={{ fontSize: 13, color: "#64748b" }}>
                Ingrese el correo electrónico y RUC de persona natural (13 dígitos)
              </div>
            </div>
            <div style={{ padding: "24px", display: "flex", flexDirection: "column", gap: 18 }}>
              <Field
                label="Correo electrónico"
                value={email}
                onChange={setEmail}
                placeholder="ejemplo@correo.com"
                hint="Se usará para notificaciones del proceso"
                error={fieldErrors.email}
                type="email"
              />
              <Field
                label="RUC de Persona Natural"
                value={ruc}
                onChange={v => setRuc(v.replace(/\D/g, "").substring(0, 13))}
                placeholder="1712345678001"
                hint="13 dígitos — cédula + 001 (ej: 1712345678001)"
                error={fieldErrors.ruc}
                maxLength={13}
              />
              <button
                onClick={handleVerificarRuc}
                disabled={loading}
                style={{
                  padding: "13px 20px", borderRadius: 10, border: "none",
                  background: loading ? "#94a3b8" : "linear-gradient(135deg, #0ea5e9, #6366f1)",
                  color: "#fff", fontWeight: 700, fontSize: 15, cursor: loading ? "default" : "pointer",
                  display: "flex", alignItems: "center", justifyContent: "center", gap: 8,
                  transition: "all 0.2s", transform: loading ? "none" : "translateY(0)",
                  boxShadow: loading ? "none" : "0 4px 12px #0ea5e940"
                }}
              >
                {loading ? <><Spinner /> Verificando en SRI...</> : <><IdIcon size={18} /> Verificar RUC</>}
              </button>
            </div>
          </div>
        )}

        {/* Datos del contribuyente (visible desde paso 1+) */}
        {contribuyente && step >= 1 && (
          <div style={{ animation: "fadeIn 0.4s ease", marginBottom: 20 }}>
            <DataSection
              icon={<IdIcon size={20} />}
              title="Datos del Contribuyente"
              accentColor="#10b981"
              badge={{ text: contribuyente.estadoContribuyente, color: "#10b981" }}
            >
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "14px 24px" }}>
                <InfoCard label="Nombre / Razón Social" value={contribuyente.razonSocial} />
                <InfoCard label="RUC" value={contribuyente.numeroRuc} />
                <InfoCard label="Tipo de Contribuyente" value={contribuyente.tipoContribuyente} />
                <InfoCard label="Tipo de Persona" value={contribuyente.tipoPersona} accent="#10b981" />
              </div>
              <div style={{ marginTop: 10, padding: "8px 12px", background: "#f0fdf4", borderRadius: 8, display: "flex", alignItems: "center", gap: 6 }}>
                <CheckIcon size={14} color="#10b981" />
                <span style={{ fontSize: 12, color: "#166534" }}>Correo registrado: <strong>{email}</strong></span>
              </div>
            </DataSection>
          </div>
        )}

        {/* PASO 1: Matrícula vehículo */}
        {step === 1 && (
          <div style={{ background: "#fff", borderRadius: 16, border: "1px solid #e2e8f0", overflow: "hidden", boxShadow: "0 1px 3px rgba(0,0,0,0.06)", animation: "fadeIn 0.4s ease" }}>
            <div style={{ padding: "20px 24px", borderBottom: "1px solid #f1f5f9", background: "linear-gradient(135deg, #6366f108, #8b5cf608)" }}>
              <div style={{ fontWeight: 800, color: "#0f172a", fontSize: 17, marginBottom: 4 }}>Datos del Vehículo</div>
              <div style={{ fontSize: 13, color: "#64748b" }}>Ingrese la matrícula del vehículo para consultar su información</div>
            </div>
            <div style={{ padding: "24px", display: "flex", flexDirection: "column", gap: 18 }}>
              <Field
                label="Número de Matrícula / Placa"
                value={placa}
                onChange={v => setPlaca(v.toUpperCase().replace(/[^A-Z0-9]/g, "").substring(0, 8))}
                placeholder="ABC1234"
                hint="Formato: 3 letras + 4 dígitos (ej: ABC1234)"
                error={fieldErrors.placa}
                maxLength={8}
              />
              <button
                onClick={handleConsultarVehiculo}
                disabled={loading}
                style={{
                  padding: "13px 20px", borderRadius: 10, border: "none",
                  background: loading ? "#94a3b8" : "linear-gradient(135deg, #6366f1, #8b5cf6)",
                  color: "#fff", fontWeight: 700, fontSize: 15, cursor: loading ? "default" : "pointer",
                  display: "flex", alignItems: "center", justifyContent: "center", gap: 8,
                  boxShadow: loading ? "none" : "0 4px 12px #6366f140"
                }}
              >
                {loading ? <><Spinner /> Consultando SRI...</> : <><CarIcon size={18} /> Consultar Vehículo</>}
              </button>
            </div>
          </div>
        )}

        {/* Datos del vehículo (visible desde paso 2+) */}
        {vehiculo && step >= 2 && (
          <div style={{ animation: "fadeIn 0.4s ease", marginBottom: 20 }}>
            <DataSection
              icon={<CarIcon size={20} />}
              title="Información del Vehículo"
              accentColor="#6366f1"
              badge={{ text: vehiculo.numeroPlaca, color: "#6366f1" }}
            >
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "14px 24px" }}>
                <InfoCard label="Marca" value={vehiculo.marca} />
                <InfoCard label="Modelo" value={vehiculo.modelo} />
                <InfoCard label="Año" value={vehiculo.anio} />
                <InfoCard label="Color" value={vehiculo.color} />
                <InfoCard label="Clase" value={vehiculo.clase} />
                <InfoCard label="Tipo" value={vehiculo.tipo} />
                <InfoCard label="Cilindraje" value={vehiculo.cilindraje} />
                <InfoCard label="Combustible" value={vehiculo.combustible} />
              </div>
            </DataSection>
          </div>
        )}

        {/* PASO 2: Consultar ANT */}
        {step === 2 && (
          <div style={{ background: "#fff", borderRadius: 16, border: "1px solid #e2e8f0", overflow: "hidden", boxShadow: "0 1px 3px rgba(0,0,0,0.06)", animation: "fadeIn 0.4s ease" }}>
            <div style={{ padding: "20px 24px", borderBottom: "1px solid #f1f5f9", background: "linear-gradient(135deg, #f59e0b08, #ef444408)" }}>
              <div style={{ fontWeight: 800, color: "#0f172a", fontSize: 17, marginBottom: 4 }}>Consulta de Licencia — ANT</div>
              <div style={{ fontSize: 13, color: "#64748b" }}>
                Verificar puntos e infracciones de conducción
              </div>
            </div>
            <div style={{ padding: "24px" }}>
              <div style={{ padding: "12px 14px", background: "#fefce8", borderRadius: 10, border: "1px solid #fde68a", marginBottom: 16, display: "flex", gap: 8 }}>
                <AlertIcon size={16} color="#d97706" />
                <div style={{ fontSize: 12, color: "#92400e" }}>
                  <strong>Nota:</strong> La ANT tiene baja disponibilidad. Si el servicio no responde, se usará la caché Redis. Los datos en caché se actualizan cada vez que ANT responde correctamente.
                </div>
              </div>
              <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: "12px 24px", marginBottom: 18, padding: "14px", background: "#f8fafc", borderRadius: 10 }}>
                <InfoCard label="Cédula" value={ruc.substring(0, 10)} />
                <InfoCard label="Placa" value={placa} />
              </div>
              <button
                onClick={handleConsultarLicencia}
                disabled={loading}
                style={{
                  width: "100%", padding: "13px 20px", borderRadius: 10, border: "none",
                  background: loading ? "#94a3b8" : "linear-gradient(135deg, #f59e0b, #ef4444)",
                  color: "#fff", fontWeight: 700, fontSize: 15, cursor: loading ? "default" : "pointer",
                  display: "flex", alignItems: "center", justifyContent: "center", gap: 8,
                  boxShadow: loading ? "none" : "0 4px 12px #f59e0b40"
                }}
              >
                {loading ? <><Spinner /> Consultando ANT...</> : <><ShieldIcon size={18} /> Consultar Puntos de Licencia</>}
              </button>
            </div>
          </div>
        )}

        {/* PASO 3: Resultado final */}
        {licencia && step === 3 && (
          <div style={{ animation: "fadeIn 0.4s ease" }}>
            <DataSection
              icon={<ShieldIcon size={20} />}
              title="Puntos de Licencia — ANT"
              accentColor="#f59e0b"
              badge={{ text: licencia.estadoLicencia, color: licencia.estadoLicencia === "VIGENTE" ? "#10b981" : "#ef4444" }}
            >
              <div style={{ marginBottom: 16 }}>
                <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 10 }}>
                  <span style={{ fontSize: 12, color: "#64748b" }}>Fuente de datos:</span>
                  <CacheBadge source={licencia.fuenteDatos} />
                </div>
                <PointsBar actual={licencia.puntosActuales} maximo={licencia.puntosMaximos} />
              </div>

              {licencia.infracciones && licencia.infracciones.length > 0 ? (
                <div>
                  <div style={{ fontSize: 13, fontWeight: 700, color: "#374151", marginBottom: 10 }}>
                    Infracciones registradas ({licencia.infracciones.length})
                  </div>
                  {licencia.infracciones.map((inf, i) => (
                    <InfractionRow key={i} inf={inf} />
                  ))}
                </div>
              ) : (
                <div style={{ padding: "14px", background: "#f0fdf4", borderRadius: 10, display: "flex", alignItems: "center", gap: 8 }}>
                  <CheckIcon size={18} color="#10b981" />
                  <span style={{ fontSize: 13, color: "#166534", fontWeight: 600 }}>Sin infracciones registradas</span>
                </div>
              )}

              {licencia.fechaConsulta && (
                <div style={{ marginTop: 12, fontSize: 11, color: "#94a3b8", fontFamily: "'DM Mono', monospace" }}>
                  Última consulta: {new Date(licencia.fechaConsulta).toLocaleString("es-EC")}
                </div>
              )}
            </DataSection>

            {/* Cache info */}
            <div style={{
              marginTop: 16, padding: "14px 18px", borderRadius: 12,
              background: "linear-gradient(135deg, #8b5cf610, #6366f110)",
              border: "1px solid #8b5cf620", display: "flex", alignItems: "center", gap: 10
            }}>
              <DatabaseIcon size={18} color="#8b5cf6" />
              <div style={{ fontSize: 12, color: "#4c1d95" }}>
                <strong>Redis Cloud Cache:</strong> Los datos de la ANT se almacenan en caché por 1 hora (TTL activo). En caso de indisponibilidad, se sirven desde el caché de respaldo (12h).
              </div>
            </div>

            <button
              onClick={handleReset}
              style={{
                marginTop: 20, width: "100%", padding: "13px", borderRadius: 10,
                border: "1.5px solid #e2e8f0", background: "#fff",
                color: "#374151", fontWeight: 600, fontSize: 14, cursor: "pointer"
              }}
            >
              Nueva consulta
            </button>
          </div>
        )}

      </div>
    </div>
  );
}
