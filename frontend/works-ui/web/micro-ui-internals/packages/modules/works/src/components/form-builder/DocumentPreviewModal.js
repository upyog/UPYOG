import React, { useEffect, useState } from "react";

/**
 * Reusable Document Preview Modal for FileStore or local File objects.
 * Renders PDFs in an iframe and images inline, with Download and Close controls.
 */
export default function DocumentPreviewModal({ file, onClose, tr = (k) => k }) {
    const [url, setUrl] = useState("");
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");

    const fileName = file?.name || file?.fileName || "Document";
    const isImage = /\.(png|jpe?g|gif|webp|svg)$/i.test(fileName) || String(file?.type || "").startsWith("image/");

    useEffect(() => {
        if (!file) return undefined;
        let objectUrl = "";
        let alive = true;

        (async () => {
            setError("");
            setUrl("");
            if (file.file instanceof Blob) {
                objectUrl = URL.createObjectURL(file.file);
                if (alive) setUrl(objectUrl);
                return;
            }
            if (!file.fileStoreId) {
                if (alive) setError("No preview available for this file.");
                return;
            }
            setLoading(true);
            try {
                const tenantId =
                    window?.Digit?.ULBService?.getCurrentTenantId?.() ||
                    window?.Digit?.ULBService?.getStateId?.() ||
                    "pg";
                const res = await window.Digit.UploadServices.Filefetch([file.fileStoreId], tenantId);
                const rawUrl =
                    res?.data?.[file.fileStoreId] ||
                    res?.data?.fileStoreIds?.[0]?.url ||
                    "";
                const cleanUrl = rawUrl ? String(rawUrl).split(",")[0] : "";
                if (alive) {
                    if (cleanUrl) setUrl(cleanUrl);
                    else setError("Could not load file URL from FileStore.");
                }
            } catch (err) {
                if (alive) setError(err?.message || "Failed to load document preview.");
            } finally {
                if (alive) setLoading(false);
            }
        })();

        return () => {
            alive = false;
            if (objectUrl) URL.revokeObjectURL(objectUrl);
        };
    }, [file]);

    useEffect(() => {
        if (!file) return undefined;
        const onKey = (e) => {
            if (e.key === "Escape") onClose?.();
        };
        document.addEventListener("keydown", onKey);
        return () => document.removeEventListener("keydown", onKey);
    }, [file, onClose]);

    if (!file) return null;

    return (
        <div className="fb-modal-backdrop" role="dialog" aria-modal="true" aria-label={fileName} onClick={onClose}>
            <div className="fb-modal" onClick={(e) => e.stopPropagation()}>
                <div className="fb-modal__head">
                    <div className="fb-modal__title" title={fileName}>{fileName}</div>
                    <div className="fb-modal__actions">
                        {url && (
                            <a
                                href={url}
                                target="_blank"
                                rel="noreferrer"
                                download={fileName}
                                className="fb-btn fb-btn--secondary fb-btn--sm"
                            >
                                {tr("FB_DOWNLOAD")}
                            </a>
                        )}
                        <button type="button" className="fb-btn fb-btn--ghost fb-btn--sm" onClick={onClose}>
                            {tr("FB_CLOSE")}
                        </button>
                    </div>
                </div>
                <div className="fb-modal__body">
                    {loading && <div className="fb-modal__status">{tr("FB_LOADING")}</div>}
                    {error && <div className="fb-error" role="alert">{error}</div>}
                    {!loading && !error && url && (
                        isImage ? (
                            <img src={url} alt={fileName} className="fb-modal__img" />
                        ) : (
                            <iframe src={url} title={fileName} className="fb-modal__frame" />
                        )
                    )}
                </div>
            </div>
        </div>
    );
}
