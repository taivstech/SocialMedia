import React, { useEffect, useMemo, useState } from "react";
import { X, Send, Search } from "lucide-react";
import { useDispatch, useSelector } from "react-redux";
import { fetchConversations, sendMessage } from "../../redux/slices/chatSlice";
import toast from "react-hot-toast";
import { useAuth } from "../../context/AuthContext";

const SharePostModal = ({ post, onClose }) => {
  const dispatch = useDispatch();
  const { conversations } = useSelector((s) => s.chat);
  const { user: me } = useAuth();

  const [query, setQuery] = useState("");
  const [selectedId, setSelectedId] = useState(null);
  const [note, setNote] = useState("");
  const [isSending, setIsSending] = useState(false);

  useEffect(() => {
    // Ensure we have conversations to pick from
    dispatch(fetchConversations());
  }, [dispatch]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return conversations;
    return conversations.filter((conv) => {
      const isGroup = conv.type === "GROUP";
      const title = isGroup
        ? (conv.name || "Group")
        : (conv.participants || []).find((p) => String(p.user_id) !== String(me?.id))
            ?.username;
      return (title || "").toLowerCase().includes(q);
    });
  }, [conversations, query, me?.id]);

  const handleSend = async () => {
    if (!selectedId) {
      toast.error("Pick a conversation");
      return;
    }
    setIsSending(true);
    try {
      const authorId = post.author_id || post.authorId;
      const authorUsername = post.author_username || post.authorUsername;
      const content = post.content || "";

      await dispatch(
        sendMessage({
          conversationId: selectedId,
          messageText: note?.trim() ? note.trim() : "Shared a post",
          attachments: {
            type: "POST",
            postId: post.id,
            authorId,
            authorUsername,
            previewText: content.slice(0, 200),
          },
        })
      ).unwrap();

      toast.success("Shared!");
      onClose?.();
    } catch (e) {
      toast.error(e || "Failed to share");
    } finally {
      setIsSending(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
      <div className="w-full max-w-lg bg-white rounded-xl shadow-xl overflow-hidden">
        <div className="flex items-center justify-between px-5 py-4 border-b">
          <h3 className="font-semibold text-gray-900">Share via message</h3>
          <button onClick={onClose} className="p-2 rounded-lg hover:bg-gray-100 transition">
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-5 space-y-4">
          <div className="relative">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search conversations..."
              className="w-full pl-9 pr-3 py-2 border border-gray-300 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
            />
          </div>

          <div className="max-h-64 overflow-y-auto border border-gray-200 rounded-lg divide-y">
            {filtered.length === 0 ? (
              <div className="p-4 text-sm text-gray-500 text-center">No conversations</div>
            ) : (
              filtered.map((conv) => {
                const isGroup = conv.type === "GROUP";
                const other = isGroup
                  ? null
                  : (conv.participants || []).find((p) => String(p.user_id) !== String(me?.id));
                const title = isGroup ? (conv.name || "Group") : (other?.username || "User");
                return (
                  <button
                    key={conv.id}
                    type="button"
                    onClick={() => setSelectedId(conv.id)}
                    className={`w-full text-left p-4 hover:bg-gray-50 transition ${
                      String(selectedId) === String(conv.id) ? "bg-indigo-50" : ""
                    }`}
                  >
                    <div className="flex items-center justify-between gap-3">
                      <div className="min-w-0">
                        <p className="font-medium text-gray-900 truncate">{title}</p>
                        <p className="text-xs text-gray-500 truncate">
                          {isGroup ? "Group" : "Direct message"}
                        </p>
                      </div>
                      {String(selectedId) === String(conv.id) && (
                        <span className="text-xs px-2 py-1 rounded-full bg-indigo-600 text-white">
                          Selected
                        </span>
                      )}
                    </div>
                  </button>
                );
              })
            )}
          </div>

          <textarea
            value={note}
            onChange={(e) => setNote(e.target.value)}
            placeholder="Add a message (optional)..."
            className="w-full min-h-20 p-3 border border-gray-300 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent text-sm"
          />

          <button
            onClick={handleSend}
            disabled={isSending}
            className="w-full flex items-center justify-center gap-2 px-4 py-2.5 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition disabled:opacity-50"
          >
            <Send className="w-4 h-4" />
            Share
          </button>
        </div>
      </div>
    </div>
  );
};

export default SharePostModal;

