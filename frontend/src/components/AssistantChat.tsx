import {useEffect, useLayoutEffect, useRef, useState} from "react";
import type {AssistantMessage} from "../models/Assistant";
import {askAssistant} from "../services/assistantService";
import {getApiError} from "../api/getApiError";
import "./ui/AssistantChat.css";

const suggestions = ["Total subscribers", "Active bots", "Active communities", "Quick summary"];
const compact = "(max-width: 768px), (pointer: coarse) and (max-height: 500px)";

function ChatIcon() {
    return (
        <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor"
            strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
            <path d="M7 4h10a4 4 0 0 1 4 4v7a4 4 0 0 1-4 4h-7l-6 3v-4a4 4 0 0 1-1-3V8a4 4 0 0 1 4-4Z"/>
            <path d="M8 14v-2m4 2V8m4 6v-4"/>
        </svg>
    );
}

function createMessage(message: Omit<AssistantMessage, "id" | "timestamp">) {
    return {...message, id: crypto.randomUUID(), timestamp: Date.now()};
}

function AssistantChat() {
    const [open, setOpen] = useState(false);
    const [draft, setDraft] = useState("");
    const [showTopics, setShowTopics] = useState(false);
    const [busy, setBusy] = useState(false);
    const [messages, setMessages] = useState<AssistantMessage[]>([]);
    const log = useRef<HTMLDivElement>(null);
    const input = useRef<HTMLInputElement>(null);
    const launcher = useRef<HTMLButtonElement>(null);

    const panel = useRef<HTMLDialogElement>(null);

    useLayoutEffect(() => {
        const dialog = panel.current;
        if (!open || !dialog) return;

        const mobile = window.matchMedia(compact);
        const viewport = window.visualViewport;
        const previousOverflow = document.body.style.overflow;

        function fit() {
            if (!dialog || !viewport || !mobile.matches || viewport.scale !== 1) return;
            dialog.style.setProperty("--chat-height", viewport.height + "px");
            dialog.style.setProperty("--chat-top", viewport.offsetTop + "px");
            if (log.current) log.current.scrollTop = log.current.scrollHeight;
        }

        function display() {
            if (!dialog) return;
            dialog.close();
            document.body.style.overflow = mobile.matches ? "hidden" : previousOverflow;
            if (mobile.matches) {
                dialog.showModal();
                fit();
            } else {
                dialog.show();
                input.current?.focus({preventScroll: true});
            }
        }

        display();
        mobile.addEventListener("change", display);
        viewport?.addEventListener("resize", fit);
        viewport?.addEventListener("scroll", fit);
        return () => {
            mobile.removeEventListener("change", display);
            viewport?.removeEventListener("resize", fit);
            viewport?.removeEventListener("scroll", fit);
            document.body.style.overflow = previousOverflow;
            dialog.close();
        };
    }, [open]);

    useEffect(() => {
        if (log.current) log.current.scrollTop = log.current.scrollHeight;
    }, [open, messages, busy, showTopics]);

    function close() {
        setShowTopics(false);
        setOpen(false);
        requestAnimationFrame(() => launcher.current?.focus({preventScroll: true}));
    }

    function add(message: Omit<AssistantMessage, "id" | "timestamp">) {
        const item = createMessage(message);
        setMessages(previous => [...previous, item]);
    }

    async function send(text: string, fromTopic = false) {
        const question = text.trim();
        if (!question || busy) return;

        add({role: "user", content: question});
        setShowTopics(false);
        if (!fromTopic) setDraft("");
        setBusy(true);
        if (!window.matchMedia(compact).matches) input.current?.focus();

        try {
            const {answer, source} = await askAssistant(question);
            add({role: "assistant", content: answer, source});
        } catch (error) {
            add({role: "assistant", content: getApiError(error, "Please try again.")});
        } finally {
            setBusy(false);
        }
    }

    return (
        <div className="assistant-chat">
            <button ref={launcher} className="chat-launcher" aria-label="Open AI Assistant" hidden={open} onClick={() => setOpen(true)}>
                <ChatIcon /> <span>AI Assistant</span>
            </button>

            {open && (
                <dialog ref={panel} aria-label="AI Assistant"
                    onCancel={e => { e.preventDefault(); close(); }}
                    onKeyDown={e => { if (e.key === "Escape") close(); }}>
                    <header>
                        {messages.length ? (
                            <button type="button" aria-expanded={showTopics} aria-controls={showTopics ? "chat-topics" : undefined}
                                style={{width: "auto", fontSize: 16, color: "#78ccff", paddingInline: 8}}
                                onClick={() => setShowTopics(value => !value)}>
                                {showTopics ? "← Back to chat" : "Quick questions ▾"}
                            </button>
                        ) : <strong><ChatIcon /> AI Assistant</strong>}
                        <button aria-label="Close chat" onClick={close}>×</button>
                    </header>

                    {(!messages.length || showTopics) && (
                        <div className="chat-log" id="chat-topics" role="group" aria-label="Quick questions">
                            <h2>What would you like to check?</h2>
                            <p>Ask about your dashboard or choose a topic.</p>
                            {suggestions.map(q => (
                                <button key={q} disabled={busy} onClick={() => send(q, true)}>
                                    {q}<span aria-hidden="true">→</span>
                                </button>
                            ))}
                        </div>
                    )}

                    <div className="chat-log" ref={log} role="log" aria-label="Messages"
                        hidden={!messages.length || showTopics}>
                        {messages.map(m => (
                            <div key={m.id} className={`chat-message ${m.role}`}>
                                {m.content}
                                <small>
                                    {m.source && `${m.source} · `}
                                    {new Date(m.timestamp).toLocaleTimeString("en-GB", {
                                        hour: "2-digit", minute: "2-digit"
                                    })}
                                </small>
                            </div>
                        ))}

                        {busy && <small>Checking your dashboard…</small>}
                    </div>

                    <small>Gemini may receive your question. Never share keys or passwords.</small>
                    <form onSubmit={e => { e.preventDefault(); void send(draft); }}>
                        <input enterKeyHint="send" autoComplete="off" ref={input} value={draft} maxLength={500}
                            aria-label="Dashboard question" placeholder="Ask a question…"
                            onChange={e => setDraft(e.target.value)} />
                        <button disabled={busy || !draft.trim()}>Send</button>
                    </form>
                </dialog>
            )}
        </div>
    );
}

export default AssistantChat;
