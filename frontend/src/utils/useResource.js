import { useEffect, useState } from 'react'

export function useResource(key, load) {
  const [resource, setResource] = useState({})
  useEffect(() => {
    const controller = new AbortController()
    Promise.resolve()
      .then(() => load(controller.signal))
      .then((data) => {
        if (!controller.signal.aborted) setResource({ key, data })
      })
      .catch((error) => {
        if (!controller.signal.aborted) setResource({ key, error: error.message })
      })
    return () => controller.abort()
  }, [key, load])
  return resource.key === key ? resource : {}
}
