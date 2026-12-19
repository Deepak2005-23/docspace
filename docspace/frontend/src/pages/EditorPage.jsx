import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { EditorContent, useEditor } from '@tiptap/react'
import StarterKit from '@tiptap/starter-kit'
import Underline from '@tiptap/extension-underline'
import { api } from '../api.js'
import Toolbar from '../components/Toolbar.jsx'
import ShareModal from '../components/ShareModal.jsx'

/** Stored content is Tiptap JSON. Anything else (e.g. plain text from Postman) is shown as paragraphs. */
function toEditorContent(raw) {
  if (!raw) return ''
  try {
    const parsed = JSON.parse(raw)
    if (parsed && parsed.type === 'doc') return parsed
  } catch {
    /* not JSON */
  }
  const escape = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  return String(raw)
    .split(/\r?\n/)
    .map((line) => `<p>${escape(line)}</p>`)
    .join('')
}

export default function EditorPage() {
  const { id } = useParams()
  const [doc, setDoc] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    setDoc(null)
    setError('')
    api.getDocument(id).then(setDoc).catch((err) => setError(err.message))
  }, [id])

  if (error) {
    return (
      <div className="page">
        <div className="notice">
          <p className="error">{error}</p>
          <Link to="/" className="btn">Back to documents</Link>
        </div>
      </div>
    )
  }
  if (!doc) return <div className="page"><p className="muted notice">Opening document…</p></div>

  return <DocumentEditor key={doc.id} doc={doc} />
}

function DocumentEditor({ doc }) {
  const canEdit = doc.role === 'OWNER' || doc.role === 'EDIT'
  const isOwner = doc.role === 'OWNER'

  const [title, setTitle] = useState(doc.title)
  const [status, setStatus] = useState('saved') // 'saved' | 'dirty' | 'saving' | 'error'
  const [message, setMessage] = useState('')
  const [showShare, setShowShare] = useState(false)

  const editor = useEditor({
    extensions: [StarterKit, Underline],
    content: toEditorContent(doc.content),
    editable: canEdit,
    onUpdate: () => setStatus('dirty'),
  })

  const save = useCallback(async () => {
    if (!editor || !canEdit) return
    setStatus('saving')
    setMessage('')
    try {
      await api.updateDocument(doc.id, title, JSON.stringify(editor.getJSON()))
      setStatus('saved')
    } catch (err) {
      setStatus('error')
      setMessage(err.message)
    }
  }, [editor, canEdit, doc.id, title])

  // Ctrl/Cmd + S saves
  useEffect(() => {
    const onKey = (e) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') {
        e.preventDefault()
        save()
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [save])

  // Warn before closing the tab with unsaved changes
  useEffect(() => {
    if (status !== 'dirty') return
    const warn = (e) => {
      e.preventDefault()
      e.returnValue = ''
    }
    window.addEventListener('beforeunload', warn)
    return () => window.removeEventListener('beforeunload', warn)
  }, [status])

  const statusText = { saved: 'All changes saved', dirty: 'Unsaved changes', saving: 'Saving…', error: 'Save failed' }[status]

  return (
    <div className="page editor-page">
      <header className="topbar">
        <Link to="/" className="back">← Documents</Link>
        <div className="topbar-right">
          {canEdit ? (
            <span className={`save-state ${status}`} aria-live="polite">{statusText}</span>
          ) : (
            <span className="role role-view">View only</span>
          )}
          {isOwner && <button className="btn" onClick={() => setShowShare(true)}>Share</button>}
          {canEdit && (
            <button className="btn primary" onClick={save} disabled={status === 'saving' || status === 'saved'}>
              Save
            </button>
          )}
        </div>
      </header>

      {canEdit && <Toolbar editor={editor} />}

      <main className="sheet-wrap">
        <article className="sheet">
          <input
            className="title-input"
            value={title}
            readOnly={!canEdit}
            aria-label="Document title"
            placeholder="Untitled document"
            onChange={(e) => {
              setTitle(e.target.value)
              setStatus('dirty')
            }}
          />
          <p className="byline">
            {isOwner ? 'Owned by you' : `Owned by ${doc.ownerName}`}
            {!canEdit && ' · You can read this document but not change it'}
          </p>
          {message && <p className="error" role="alert">{message}</p>}
          <EditorContent editor={editor} className="editor" />
        </article>
      </main>

      {showShare && <ShareModal documentId={doc.id} onClose={() => setShowShare(false)} />}
    </div>
  )
}
