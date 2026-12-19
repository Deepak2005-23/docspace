import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../api.js'
import { useAuth } from '../auth.jsx'

function formatDate(iso) {
  return new Date(iso).toLocaleString(undefined, { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
}

export default function Dashboard() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const fileInput = useRef(null)

  const [tab, setTab] = useState('mine') // 'mine' | 'shared'
  const [search, setSearch] = useState('')
  const [docs, setDocs] = useState({ mine: [], shared: [] })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const load = useCallback(async (q) => {
    try {
      setDocs(await api.listDocuments(q))
      setError('')
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }, [])

  // Search runs 300ms after the user stops typing.
  useEffect(() => {
    const t = setTimeout(() => load(search.trim()), 300)
    return () => clearTimeout(t)
  }, [search, load])

  async function createNew() {
    try {
      const doc = await api.createDocument('Untitled document')
      navigate(`/doc/${doc.id}`)
    } catch (err) {
      setError(err.message)
    }
  }

  async function onUpload(e) {
    const file = e.target.files[0]
    e.target.value = ''
    if (!file) return
    try {
      const doc = await api.uploadDocument(file)
      navigate(`/doc/${doc.id}`)
    } catch (err) {
      setError(err.message)
    }
  }

  async function rename(doc) {
    const title = window.prompt('New document name', doc.title)
    if (!title || !title.trim() || title.trim() === doc.title) return
    try {
      await api.renameDocument(doc.id, title.trim())
      load(search.trim())
    } catch (err) {
      setError(err.message)
    }
  }

  async function remove(doc) {
    if (!window.confirm(`Delete "${doc.title}"? This also removes it for everyone it was shared with.`)) return
    try {
      await api.deleteDocument(doc.id)
      load(search.trim())
    } catch (err) {
      setError(err.message)
    }
  }

  const list = docs[tab]

  return (
    <div className="page">
      <header className="topbar">
        <span className="wordmark small">DocSpace</span>
        <div className="topbar-right">
          <span className="who">{user?.name}</span>
          <button className="btn ghost" onClick={logout}>Log out</button>
        </div>
      </header>

      <main className="dashboard">
        <div className="dash-head">
          <h1>Documents</h1>
          <div className="dash-actions">
            <input ref={fileInput} type="file" accept=".txt,.md,.markdown" hidden onChange={onUpload} />
            <button className="btn" onClick={() => fileInput.current.click()}>Upload .txt or .md</button>
            <button className="btn primary" onClick={createNew}>New document</button>
          </div>
        </div>

        <div className="dash-tools">
          <div className="tabs" role="tablist">
            <button role="tab" aria-selected={tab === 'mine'} className={tab === 'mine' ? 'tab active' : 'tab'} onClick={() => setTab('mine')}>
              My documents <span className="count">{docs.mine.length}</span>
            </button>
            <button role="tab" aria-selected={tab === 'shared'} className={tab === 'shared' ? 'tab active' : 'tab'} onClick={() => setTab('shared')}>
              Shared with me <span className="count">{docs.shared.length}</span>
            </button>
          </div>
          <input
            className="search"
            type="search"
            placeholder="Search by title"
            aria-label="Search documents by title"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>

        {error && <p className="error" role="alert">{error}</p>}

        {loading ? (
          <p className="muted">Loading documents…</p>
        ) : list.length === 0 ? (
          <div className="empty">
            {search ? (
              <p>No documents match “{search}”. Try a different title.</p>
            ) : tab === 'mine' ? (
              <p>You have no documents yet. Start a new one or upload a .txt or .md file.</p>
            ) : (
              <p>Nothing has been shared with you yet. When someone shares a document with your email, it shows up here.</p>
            )}
          </div>
        ) : (
          <ul className="doc-list">
            {list.map((d) => (
              <li key={d.id} className="doc-row">
                <Link to={`/doc/${d.id}`} className="doc-main">
                  <span className="doc-title">{d.title}</span>
                  <span className="doc-meta">
                    {tab === 'shared' ? `From ${d.ownerName}` : 'You'} · Edited {formatDate(d.updatedAt)}
                  </span>
                </Link>
                <span className={`role role-${d.role.toLowerCase()}`}>
                  {d.role === 'OWNER' ? 'Owner' : d.role === 'EDIT' ? 'Can edit' : 'View only'}
                </span>
                {d.role === 'OWNER' && (
                  <span className="row-actions">
                    <button className="btn ghost" onClick={() => rename(d)}>Rename</button>
                    <button className="btn ghost danger" onClick={() => remove(d)}>Delete</button>
                  </span>
                )}
              </li>
            ))}
          </ul>
        )}
      </main>
    </div>
  )
}
