import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

export default function ShareModal({ documentId, onClose }) {
  const [email, setEmail] = useState('')
  const [permission, setPermission] = useState('VIEW')
  const [shares, setShares] = useState([])
  const [error, setError] = useState('')
  const [info, setInfo] = useState('')
  const [busy, setBusy] = useState(false)

  const loadShares = useCallback(async () => {
    try {
      setShares(await api.listShares(documentId))
    } catch (err) {
      setError(err.message)
    }
  }, [documentId])

  useEffect(() => {
    loadShares()
  }, [loadShares])

  useEffect(() => {
    const onKey = (e) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  async function submit(e) {
    e.preventDefault()
    setError('')
    setInfo('')
    setBusy(true)
    try {
      const res = await api.shareDocument(documentId, email.trim(), permission)
      setInfo(`Shared with ${res.name} (${res.permission === 'EDIT' ? 'can edit' : 'view only'}).`)
      setEmail('')
      loadShares()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  async function remove(userId) {
    try {
      await api.removeShare(documentId, userId)
      loadShares()
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <div className="modal-backdrop" onMouseDown={onClose}>
      <div className="modal" role="dialog" aria-modal="true" aria-labelledby="share-title" onMouseDown={(e) => e.stopPropagation()}>
        <h2 id="share-title">Share this document</h2>

        <form onSubmit={submit} className="share-form">
          <label>
            Person's email
            <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="ajay@example.com" required autoFocus />
          </label>
          <label>
            Access
            <select value={permission} onChange={(e) => setPermission(e.target.value)}>
              <option value="VIEW">Can view</option>
              <option value="EDIT">Can edit</option>
            </select>
          </label>
          <button className="btn primary" disabled={busy}>{busy ? 'Sharing…' : 'Share'}</button>
        </form>

        {error && <p className="error" role="alert">{error}</p>}
        {info && <p className="success" role="status">{info}</p>}

        <h3>People with access</h3>
        {shares.length === 0 ? (
          <p className="muted">Only you can open this document.</p>
        ) : (
          <ul className="share-list">
            {shares.map((s) => (
              <li key={s.userId}>
                <span>
                  <strong>{s.name}</strong>
                  <span className="muted"> {s.email}</span>
                </span>
                <span className={`role role-${s.permission.toLowerCase()}`}>{s.permission === 'EDIT' ? 'Can edit' : 'View only'}</span>
                <button className="btn ghost danger" onClick={() => remove(s.userId)}>Remove</button>
              </li>
            ))}
          </ul>
        )}

        <div className="modal-foot">
          <button className="btn" onClick={onClose}>Done</button>
        </div>
      </div>
    </div>
  )
}
