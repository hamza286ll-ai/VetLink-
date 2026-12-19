import { useCallback, useRef, type CompositionEventHandler, type KeyboardEventHandler } from "react";

interface UseCompositionOptions<T extends HTMLElement> {
  onKeyDown?: KeyboardEventHandler<T>;
  onCompositionStart?: CompositionEventHandler<T>;
  onCompositionEnd?: CompositionEventHandler<T>;
}

export function useComposition<T extends HTMLElement>(options: UseCompositionOptions<T> = {}) {
  const isComposingRef = useRef(false);

  const onCompositionStart = useCallback<CompositionEventHandler<T>>(
    (event) => {
      isComposingRef.current = true;
      options.onCompositionStart?.(event);
    },
    [options],
  );

  const onCompositionEnd = useCallback<CompositionEventHandler<T>>(
    (event) => {
      isComposingRef.current = false;
      options.onCompositionEnd?.(event);
    },
    [options],
  );

  const onKeyDown = useCallback<KeyboardEventHandler<T>>(
    (event) => {
      if (event.key === "Enter" && isComposingRef.current) {
        return;
      }
      options.onKeyDown?.(event);
    },
    [options],
  );

  return {
    onCompositionStart,
    onCompositionEnd,
    onKeyDown,
    isComposing: () => isComposingRef.current,
  };
}
