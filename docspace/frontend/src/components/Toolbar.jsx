// Formatting toolbar for the Tiptap editor.
export default function Toolbar({ editor }) {
  if (!editor) return null

  const items = [
    { label: 'Bold', text: 'B', cls: 'tb-bold', active: () => editor.isActive('bold'), run: () => editor.chain().focus().toggleBold().run() },
    { label: 'Italic', text: 'I', cls: 'tb-italic', active: () => editor.isActive('italic'), run: () => editor.chain().focus().toggleItalic().run() },
    { label: 'Underline', text: 'U', cls: 'tb-underline', active: () => editor.isActive('underline'), run: () => editor.chain().focus().toggleUnderline().run() },
    'sep',
    { label: 'Heading 1', text: 'H1', active: () => editor.isActive('heading', { level: 1 }), run: () => editor.chain().focus().toggleHeading({ level: 1 }).run() },
    { label: 'Heading 2', text: 'H2', active: () => editor.isActive('heading', { level: 2 }), run: () => editor.chain().focus().toggleHeading({ level: 2 }).run() },
    { label: 'Heading 3', text: 'H3', active: () => editor.isActive('heading', { level: 3 }), run: () => editor.chain().focus().toggleHeading({ level: 3 }).run() },
    'sep',
    { label: 'Bullet list', text: '• List', active: () => editor.isActive('bulletList'), run: () => editor.chain().focus().toggleBulletList().run() },
    { label: 'Numbered list', text: '1. List', active: () => editor.isActive('orderedList'), run: () => editor.chain().focus().toggleOrderedList().run() },
  ]

  return (
    <div className="toolbar" role="toolbar" aria-label="Formatting">
      {items.map((item, i) =>
        item === 'sep' ? (
          <span key={i} className="tb-sep" />
        ) : (
          <button
            key={item.label}
            type="button"
            className={`tb ${item.cls || ''} ${item.active() ? 'on' : ''}`}
            aria-label={item.label}
            aria-pressed={item.active()}
            title={item.label}
            onMouseDown={(e) => e.preventDefault()} /* keep the text selection */
            onClick={item.run}
          >
            {item.text}
          </button>
        ),
      )}
    </div>
  )
}
