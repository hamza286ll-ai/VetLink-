import { useCallback, useEffect, useMemo } from "react";
import { trpc } from "@/lib/trpc";

/**
 * CA-01 / F-03: Cookie-only authentication hook.
 * Never reads or writes VetLink session tokens in localStorage or sessionStorage.
 */
export function useAuth() {
  const utils = trpc.useUtils();

  const meQuery = trpc.auth.me.useQuery(undefined, {
    retry: false,
    refetchOnWindowFocus: false,
  });

  const logoutMutation = trpc.auth.logout.useMutation({
    onSuccess: async () => {
      utils.auth.me.setData(undefined, null);
      await utils.invalidate();
    },
  });

  const logoutAllMutation = trpc.auth.logoutAll.useMutation({
    onSuccess: async () => {
      utils.auth.me.setData(undefined, null);
      await utils.invalidate();
    },
  });

  const logout = useCallback(async () => {
    try {
      await logoutMutation.mutateAsync();
    } finally {
      utils.auth.me.setData(undefined, null);
    }
  }, [logoutMutation, utils]);

  const logoutAll = useCallback(async () => {
    try {
      await logoutAllMutation.mutateAsync();
    } finally {
      utils.auth.me.setData(undefined, null);
    }
  }, [logoutAllMutation, utils]);

  // Keep only non-secret display name in localStorage
  useEffect(() => {
    if (meQuery.data) {
      try {
        localStorage.setItem(
          "vetlink-user-display",
          JSON.stringify({ name: meQuery.data.name }),
        );
      } catch {
        // Ignore storage quota/privacy errors
      }
    } else if (meQuery.isFetched) {
      try {
        localStorage.removeItem("vetlink-user-display");
      } catch {
        // Ignore storage errors
      }
    }
  }, [meQuery.data, meQuery.isFetched]);

  return useMemo(
    () => ({
      user: meQuery.data ?? null,
      loading: meQuery.isLoading || logoutMutation.isPending,
      error: meQuery.error ?? logoutMutation.error ?? null,
      isAuthenticated: Boolean(meQuery.data),
      refresh: () => meQuery.refetch(),
      logout,
      logoutAll,
    }),
    [meQuery, logoutMutation.isPending, logoutMutation.error, logout, logoutAll],
  );
}
