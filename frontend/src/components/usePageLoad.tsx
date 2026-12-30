import {useEffect, useEffectEvent, useState} from "react";
import {getApiError} from "../api/getApiError";
import "./ui/Button.css";


export function usePageLoad<T>(
    load: () => Promise<T>,
    apply: (data: T) => void
) {

    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [attempt, setAttempt] = useState(0);
    const request = useEffectEvent(load);
    const accept = useEffectEvent(apply);


    useEffect(() => {

        let cancelled = false;

        async function run() {

            try {

                const data = await request();

                if (cancelled) return;

                if (data == null || data === "") {
                    setError("Empty server response");
                    return;
                }

                accept(data);

            } catch (err) {

                if (!cancelled) {
                    setError(
                        getApiError(err, "Failed to load data")
                    );
                }

            } finally {

                if (!cancelled) {
                    setLoading(false);
                }

            }

        }

        void run();

        return () => {
            cancelled = true;
        };

    }, [attempt]);


    function retry() {

        setError("");
        setLoading(true);
        setAttempt(n => n + 1);

    }


    if (loading) {
        return <p role="status">Loading...</p>;
    }


    if (error) {

        return (
            <div role="alert">

                <p>{error}</p>

                <button
                    className="btn"
                    onClick={retry}
                >
                    Retry
                </button>

            </div>
        );

    }

    return null;

}
