import React, { useEffect, useMemo, useState } from "react";
import { X, Search, Users } from "lucide-react";
import { useDispatch, useSelector } from "react-redux";
import { fetchFollowers, fetchFollowing } from "../../redux/slices/userSlice";
import { createGroupConversation } from "../../redux/slices/chatSlice";
import toast from "react-hot-toast";

const CreateGroupModal = ({ onClose, onCreated }) => {
  const dispatch = useDispatch();
  const { followers, following } = useSelector((s) => s.users);

  const [name, setName] = useState("");
  const [query, setQuery] = useState("");
  const [selected, setSelected] = useState([]); // userIds
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    // load candidates (connections)
    dispatch(fetchFollowers());
    dispatch(fetchFollowing());
  }, [dispatch]);

  const candidates = useMemo(() => {
    const map = new Map();
    [...(followers || []), ...(following || [])].forEach((u) => {
      if (u?.userId) map.set(String(u.userId), u);
    });
    return Array.from(map.values());
  }, [followers, following]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return candidates;
    return candidates.filter((u) => {
      const label = `${u.name || ""} ${u.username || ""}`.toLowerCase();
      return label.includes(q);
    });
  }, [candidates, query]);

  const toggle = (userId) => {
    const id = String(userId);
    setSelected((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const handleCreate = async () => {
    const trimmed = name.trim();
    if (!trimmed) return toast.error("Group name is required");
    if (selected.length < 2) return toast.error("Pick at least 2 members");

    setIsSubmitting(true);
    try {
      const conv = await dispatch(
        createGroupConversation({
          name: trimmed,
          participantIds: selected,
        })
      ).unwrap();
      toast.success("Group created");
      onCreated?.(conv);
      onClose?.();
    } catch (e) {
      toast.error(e || "Failed to create group");
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
      <div className="w-full max-w-lg bg-white rounded-xl shadow-xl overflow-hidden">
        <div className="flex items-center justify-between px-5 py-4 border-b">
          <div className="flex items-center gap-2">
            <Users className="w-5 h-5 text-indigo-600" />
            <h3 className="font-semibold text-gray-900">New group</h3>
          </div>
          <button onClick={onClose} className="p-2 rounded-lg hover:bg-gray-100 transition">
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-5 space-y-4">
          <input
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="Group name"
            className="w-full px-3 py-2 border border-gray-300 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
          />

          <div className="relative">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-gray-400" />
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search your connections..."
              className="w-full pl-9 pr-3 py-2 border border-gray-300 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 focus:border-transparent"
            />
          </div>

          <div className="text-xs text-gray-500">
            Selected: <b>{selected.length}</b> (need at least 2)
          </div>

          <div className="max-h-64 overflow-y-auto border border-gray-200 rounded-lg divide-y">
            {filtered.length === 0 ? (
              <div className="p-4 text-sm text-gray-500 text-center">No connections</div>
            ) : (
              filtered.map((u) => {
                const id = String(u.userId);
                const checked = selected.includes(id);
                return (
                  <button
                    key={id}
                    type="button"
                    onClick={() => toggle(id)}
                    className={`w-full text-left p-4 hover:bg-gray-50 transition ${
                      checked ? "bg-indigo-50" : ""
                    }`}
                  >
                    <div className="flex items-center gap-3">
                      {u.avatar ? (
                        <img src={u.avatar} alt={u.username} className="w-10 h-10 rounded-full object-cover" />
                      ) : (
                        <div className="w-10 h-10 rounded-full bg-indigo-500 flex items-center justify-center text-white font-semibold">
                          {(u.username || "U").charAt(0).toUpperCase()}
                        </div>
                      )}
                      <div className="flex-1 min-w-0">
                        <p className="font-medium text-gray-900 truncate">{u.name || u.username || "User"}</p>
                        <p className="text-xs text-gray-500 truncate">@{u.username}</p>
                      </div>
                      <input type="checkbox" readOnly checked={checked} />
                    </div>
                  </button>
                );
              })
            )}
          </div>

          <button
            onClick={handleCreate}
            disabled={isSubmitting}
            className="w-full px-4 py-2.5 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition disabled:opacity-50"
          >
            Create group
          </button>
        </div>
      </div>
    </div>
  );
};

export default CreateGroupModal;

