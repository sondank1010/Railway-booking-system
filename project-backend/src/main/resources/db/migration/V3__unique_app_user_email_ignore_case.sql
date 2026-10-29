CREATE UNIQUE INDEX uq_app_user_email_lower
    ON public.app_user (lower(email));